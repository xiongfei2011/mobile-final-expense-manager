package com.example.expensemanager;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expensemanager.data.local.entity.Category;
import com.example.expensemanager.data.local.entity.Tag;
import com.example.expensemanager.ui.category.CategoryActivity;
import com.example.expensemanager.ui.category.CategoryViewModel;
import com.example.expensemanager.ui.common.UiStateView;
import com.example.expensemanager.ui.tag.TagViewModel;
import com.example.expensemanager.ui.transaction.AddEditTransactionActivity;
import com.example.expensemanager.ui.transaction.TransactionAdapter;
import com.example.expensemanager.ui.transaction.TransactionDetailBottomSheet;
import com.example.expensemanager.ui.transaction.TransactionFilterBottomSheet;
import com.example.expensemanager.ui.transaction.TransactionFilterState;
import com.example.expensemanager.ui.transaction.TransactionSummary;
import com.example.expensemanager.ui.transaction.TransactionViewModel;
import com.example.expensemanager.util.Constants;
import com.example.expensemanager.util.CurrencyFormatter;
import com.example.expensemanager.util.DateRanges;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {

    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private TransactionViewModel transactionViewModel;
    private TagViewModel tagViewModel;
    private CategoryViewModel categoryViewModel;
    private TransactionAdapter transactionAdapter;

    private TextView tvSummaryCount;
    private TextView tvSummaryBalance;
    private TextView tvSummaryIncome;
    private TextView tvSummaryExpense;
    private TextInputEditText edtSearch;
    private MaterialButton btnSortOrder;
    private MaterialButton btnOpenFilters;
    private MaterialButton btnClearFilters;
    private TextView tvActiveFiltersSummary;
    private ChipGroup chipGroupFilterTags;
    private RecyclerView rvTransactions;
    private LinearLayout layoutEmptyState;
    private UiStateView uiStateTransactions;
    private MaterialButton btnEmptyClearFilters;

    private final Map<Long, String> categoryNamesById = new HashMap<>();
    private final Map<Long, Integer> tagChipIdsByTagId = new HashMap<>();
    private int allTagsChipId = View.NO_ID;
    private boolean updatingSearchText = false;
    private boolean updatingTagSelection = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.rootMain), (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, ime.bottom));
            return insets;
        });

        transactionViewModel = new ViewModelProvider(this).get(TransactionViewModel.class);
        tagViewModel = new ViewModelProvider(this).get(TagViewModel.class);
        categoryViewModel = new ViewModelProvider(this).get(CategoryViewModel.class);

        bindViews();
        setupRecyclerView();
        setupSearchAndActions();
        observeData();
    }

    private void bindViews() {
        tvSummaryCount = findViewById(R.id.tvSummaryCount);
        tvSummaryBalance = findViewById(R.id.tvSummaryBalance);
        tvSummaryIncome = findViewById(R.id.tvSummaryIncome);
        tvSummaryExpense = findViewById(R.id.tvSummaryExpense);
        edtSearch = findViewById(R.id.edtSearchTransaction);
        btnSortOrder = findViewById(R.id.btnSortOrder);
        btnOpenFilters = findViewById(R.id.btnOpenFilters);
        btnClearFilters = findViewById(R.id.btnClearFilters);
        tvActiveFiltersSummary = findViewById(R.id.tvActiveFiltersSummary);
        chipGroupFilterTags = findViewById(R.id.chipGroupFilterTags);
        rvTransactions = findViewById(R.id.rvTransactions);
        layoutEmptyState = findViewById(R.id.layoutEmptyState);
        uiStateTransactions = findViewById(R.id.uiStateTransactions);
        btnEmptyClearFilters = findViewById(R.id.btnEmptyClearFilters);
    }

    private void setupRecyclerView() {
        transactionAdapter = new TransactionAdapter(
                (transactionId, tagId) -> tagViewModel.detachTagFromTransaction(transactionId, tagId),
                item -> TransactionDetailBottomSheet.newInstance(item.transaction.id)
                        .show(getSupportFragmentManager(), "TransactionDetail")
        );
        rvTransactions.setLayoutManager(new LinearLayoutManager(this));
        rvTransactions.setAdapter(transactionAdapter);
    }

    private void setupSearchAndActions() {
        Button btnManageCategories = findViewById(R.id.btnOpenCategories);
        FloatingActionButton fabAddTx = findViewById(R.id.fabAddTransaction);

        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!updatingSearchText) {
                    transactionViewModel.setSearchQuery(s != null ? s.toString() : "");
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnSortOrder.setOnClickListener(v -> transactionViewModel.toggleSortOrder());

        btnOpenFilters.setOnClickListener(v ->
                new TransactionFilterBottomSheet()
                        .show(getSupportFragmentManager(), "TransactionFilter"));

        View.OnClickListener clearClickListener = v -> clearAllFilters();
        btnClearFilters.setOnClickListener(clearClickListener);
        btnEmptyClearFilters.setOnClickListener(clearClickListener);

        btnManageCategories.setOnClickListener(v ->
                startActivity(new Intent(this, CategoryActivity.class)));

        fabAddTx.setOnClickListener(v ->
                startActivity(new Intent(this, AddEditTransactionActivity.class)));
    }

    private void observeData() {
        categoryViewModel.getAllCategories().observe(this, categories -> {
            categoryNamesById.clear();
            if (categories != null) {
                for (Category c : categories) {
                    categoryNamesById.put(c.id, c.name);
                }
            }
            TransactionViewModel.TransactionUiModel current = transactionViewModel.getUiModel().getValue();
            if (current != null) {
                updateActiveFiltersSummary(current.filterState);
            }
        });

        tagViewModel.getAllTags().observe(this, this::renderTagFilterChips);

        transactionViewModel.getUiModel().observe(this, this::renderUiModel);
    }

    private void renderTagFilterChips(@Nullable List<Tag> tags) {
        updatingTagSelection = true;
        chipGroupFilterTags.removeAllViews();
        tagChipIdsByTagId.clear();

        Chip allChip = new Chip(this);
        allTagsChipId = View.generateViewId();
        allChip.setId(allTagsChipId);
        allChip.setText("Tất cả");
        allChip.setCheckable(true);
        allChip.setOnClickListener(v -> {
            if (!updatingTagSelection) {
                transactionViewModel.filterByTag(null);
            }
        });
        chipGroupFilterTags.addView(allChip);

        if (tags != null) {
            for (Tag tag : tags) {
                Chip tagChip = new Chip(this);
                int chipId = View.generateViewId();
                tagChip.setId(chipId);
                tagChip.setText("#" + tag.name);
                tagChip.setCheckable(true);
                tagChip.setOnClickListener(v -> {
                    if (!updatingTagSelection) {
                        transactionViewModel.filterByTag(tag.id);
                    }
                });
                tagChipIdsByTagId.put(tag.id, chipId);
                chipGroupFilterTags.addView(tagChip);
            }
        }

        syncTagChipSelection(transactionViewModel.getCurrentFilterState().tagIdFilter);
        updatingTagSelection = false;
    }

    private void renderUiModel(@Nullable TransactionViewModel.TransactionUiModel model) {
        if (model == null) {
            return;
        }
        renderSummary(model.summary);
        renderFilterControls(model.filterState);
        transactionAdapter.submitList(model.items);

        if (model.items.isEmpty()) {
            rvTransactions.setVisibility(View.GONE);
            layoutEmptyState.setVisibility(View.VISIBLE);
            if (!model.hasAnyTransactionsInDb) {
                uiStateTransactions.showEmpty(
                        getString(R.string.empty_transaction_title),
                        getString(R.string.empty_transaction_message));
                btnEmptyClearFilters.setVisibility(View.GONE);
            } else {
                uiStateTransactions.showEmpty(
                        "Không có kết quả phù hợp",
                        "Không tìm thấy giao dịch theo từ khóa hoặc bộ lọc hiện tại.");
                btnEmptyClearFilters.setVisibility(
                        model.filterState.hasActiveFilters() ? View.VISIBLE : View.GONE);
            }
        } else {
            rvTransactions.setVisibility(View.VISIBLE);
            layoutEmptyState.setVisibility(View.GONE);
        }
    }

    private void renderSummary(@NonNull TransactionSummary summary) {
        tvSummaryCount.setText(summary.count + " giao dịch");
        String balancePrefix = summary.balance < 0 ? "-" : "";
        tvSummaryBalance.setText(balancePrefix + CurrencyFormatter.formatVND(Math.abs(summary.balance)));
        int balanceColor = summary.balance < 0 ? R.color.expense : R.color.on_surface;
        tvSummaryBalance.setTextColor(ContextCompat.getColor(this, balanceColor));

        tvSummaryIncome.setText("+" + CurrencyFormatter.formatVND(summary.totalIncome));
        tvSummaryExpense.setText("-" + CurrencyFormatter.formatVND(summary.totalExpense));
    }

    private void renderFilterControls(@NonNull TransactionFilterState state) {
        btnSortOrder.setText(
                state.sortOrder == TransactionFilterState.SortOrder.NEWEST_FIRST
                        ? "Mới nhất ↓"
                        : "Cũ nhất ↑");

        int structuredCount = state.getActiveStructuredFilterCount();
        btnOpenFilters.setText(structuredCount > 0 ? "Bộ lọc (" + structuredCount + ")" : "Bộ lọc");
        btnClearFilters.setVisibility(state.hasActiveFilters() ? View.VISIBLE : View.GONE);

        String currentText = edtSearch.getText() != null ? edtSearch.getText().toString() : "";
        if (!currentText.equals(state.searchQuery)) {
            updatingSearchText = true;
            edtSearch.setText(state.searchQuery);
            edtSearch.setSelection(state.searchQuery.length());
            updatingSearchText = false;
        }

        syncTagChipSelection(state.tagIdFilter);
        updateActiveFiltersSummary(state);
    }

    private void syncTagChipSelection(@Nullable Long tagIdFilter) {
        if (allTagsChipId == View.NO_ID) {
            return;
        }
        updatingTagSelection = true;
        Integer targetId = tagIdFilter != null ? tagChipIdsByTagId.get(tagIdFilter) : allTagsChipId;
        chipGroupFilterTags.check(targetId != null ? targetId : allTagsChipId);
        updatingTagSelection = false;
    }

    private void updateActiveFiltersSummary(@NonNull TransactionFilterState state) {
        List<String> parts = new ArrayList<>();
        if (state.dateFilterOption == TransactionFilterState.DateFilterOption.CUSTOM
                && state.customFromMillis != null
                && state.customToMillis != null) {
            LocalDate start = Instant.ofEpochMilli(state.customFromMillis)
                    .atZone(DateRanges.ZONE)
                    .toLocalDate();
            LocalDate end = Instant.ofEpochMilli(state.customToMillis - 1)
                    .atZone(DateRanges.ZONE)
                    .toLocalDate();
            parts.add(SHORT_DATE.format(start) + " - " + SHORT_DATE.format(end));
        } else if (state.dateFilterOption != TransactionFilterState.DateFilterOption.ALL) {
            parts.add(state.dateFilterOption.getLabel());
        }

        if (Constants.TYPE_EXPENSE.equals(state.typeFilter)) {
            parts.add("Chi tiêu");
        } else if (Constants.TYPE_INCOME.equals(state.typeFilter)) {
            parts.add("Thu nhập");
        }

        if (state.categoryIdFilter != null) {
            String catName = categoryNamesById.get(state.categoryIdFilter);
            if (catName != null) {
                parts.add(catName);
            }
        }

        if (parts.isEmpty()) {
            tvActiveFiltersSummary.setVisibility(View.GONE);
        } else {
            tvActiveFiltersSummary.setText("Đang lọc: " + String.join(" · ", parts));
            tvActiveFiltersSummary.setVisibility(View.VISIBLE);
        }
    }

    private void clearAllFilters() {
        updatingSearchText = true;
        edtSearch.setText("");
        updatingSearchText = false;
        transactionViewModel.clearFilters();
    }
}

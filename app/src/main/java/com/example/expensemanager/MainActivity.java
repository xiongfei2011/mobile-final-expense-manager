package com.example.expensemanager;

import com.example.expensemanager.util.MoneyUtils;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expensemanager.data.model.CategoryEntity;
import com.example.expensemanager.data.model.TagEntity;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.data.model.TransactionWithDetails;
import com.example.expensemanager.ui.budget.BudgetScreen;
import com.example.expensemanager.ui.budget.SharedBudgetScreen;
import com.example.expensemanager.ui.chat.ChatScreen;
import com.example.expensemanager.ui.category.CategoryActivity;
import com.example.expensemanager.ui.dashboard.DashboardScreen;
import com.example.expensemanager.ui.debt.DebtScreen;
import com.example.expensemanager.ui.group.GroupScreen;
import com.example.expensemanager.ui.reminder.ReminderScreen;
import com.example.expensemanager.ui.common.UiStateView;
import com.example.expensemanager.ui.navigation.Screen;
import com.example.expensemanager.ui.report.ReportScreen;
import com.example.expensemanager.ui.settings.AppLock;
import com.example.expensemanager.ui.settings.SettingsScreen;
import com.example.expensemanager.ui.tag.TagViewModel;
import com.example.expensemanager.ui.transaction.AddEditTransactionActivity;
import com.example.expensemanager.ui.transaction.TransactionAdapter;
import com.example.expensemanager.ui.transaction.TransactionDetailBottomSheet;
import com.example.expensemanager.ui.transaction.TransactionFilterBottomSheet;
import com.example.expensemanager.ui.transaction.TransactionFilterState;
import com.example.expensemanager.ui.transaction.TransactionListProcessor;
import com.example.expensemanager.ui.transaction.TransactionSummary;
import com.example.expensemanager.ui.transaction.TransactionViewModel;
import com.example.expensemanager.util.DateRanges;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private static final String KEY_SCREEN = "current_screen";
    /** A {@link Screen} name to open on launch. */
    public static final String EXTRA_SCREEN = "screen";
    private MaterialToolbar toolbar;
    private BottomNavigationView bottomNavigation;
    private FrameLayout screenContainer;
    private Screen currentScreen = Screen.DASHBOARD;
    private OnBackPressedCallback backCallback;
    private TransactionViewModel transactionViewModel;
    private TagViewModel tagViewModel;
    private TransactionAdapter transactionAdapter;
    private List<TagEntity> tags = Collections.emptyList();
    private boolean tagsLoaded;
    private List<CategoryEntity> categories = Collections.emptyList();
    private BudgetScreen budgetScreen;
    private DashboardScreen dashboardScreen;
    private ReportScreen reportScreen;
    private SettingsScreen settingsScreen;
    private DebtScreen debtScreen;
    private ReminderScreen reminderScreen;
    private SharedBudgetScreen sharedBudgetScreen;
    private GroupScreen groupScreen;
    private ChatScreen chatScreen;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets safeArea = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            view.setPadding(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom);
            // The root owns insets so Material views do not apply them a second time.
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(findViewById(R.id.main));

        toolbar = findViewById(R.id.toolbar);
        bottomNavigation = findViewById(R.id.bottom_navigation);
        screenContainer = findViewById(R.id.screen_container);
        backCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                showScreen(currentScreen.isChild() ? Screen.MORE : Screen.DASHBOARD);
            }
        };
        getOnBackPressedDispatcher().addCallback(this, backCallback);

        budgetScreen = new BudgetScreen(this);
        dashboardScreen = new DashboardScreen(this, this::showScreen);
        reportScreen = new ReportScreen(this);
        settingsScreen = new SettingsScreen(this);
        debtScreen = new DebtScreen(this);
        reminderScreen = new ReminderScreen(this);
        sharedBudgetScreen = new SharedBudgetScreen(this);
        groupScreen = new GroupScreen(this);
        chatScreen = new ChatScreen(this);
        transactionViewModel = new ViewModelProvider(this).get(TransactionViewModel.class);
        tagViewModel = new ViewModelProvider(this).get(TagViewModel.class);
        transactionAdapter = new TransactionAdapter(tagViewModel::detachTagFromTransaction,
                item -> TransactionDetailBottomSheet.newInstance(item.transaction.id)
                        .show(getSupportFragmentManager(), "TransactionDetail"));
        // Observed for the whole activity so the list is ready whenever its tab is shown.
        transactionViewModel.getDisplayedTransactions().observe(this, list -> {
            transactionAdapter.submitList(list);
            if (currentScreen == Screen.TRANSACTION) {
                renderTransactionState();
            }
        });
        transactionViewModel.getFilterState().observe(this, state -> {
            if (currentScreen == Screen.TRANSACTION) {
                renderTransactionState();
            }
        });
        transactionViewModel.getAllCategories().observe(this, list -> {
            categories = list;
            if (currentScreen == Screen.TRANSACTION) {
                renderTransactionState();
            }
        });
        tagViewModel.getAllTags().observe(this, list -> {
            tags = list;
            tagsLoaded = true;
            if (currentScreen == Screen.TRANSACTION) {
                renderTransactionState();
            }
        });

        bottomNavigation.setOnItemSelectedListener(item -> {
            showScreen(Screen.fromMenuId(item.getItemId()));
            return true;
        });
        bottomNavigation.setOnItemReselectedListener(item -> {
            // Keep the current view; reselecting a tab must not recreate a screen.
        });
        toolbar.setNavigationOnClickListener(view -> showScreen(Screen.MORE));

        // A notification can ask for a tab; after rotation the saved tab wins.
        Screen restoredScreen = Screen.fromSavedName(savedInstanceState != null
                ? savedInstanceState.getString(KEY_SCREEN) : getIntent().getStringExtra(EXTRA_SCREEN));
        showScreen(restoredScreen);
    }

    private void showScreen(Screen screen) {
        if (currentScreen == screen && screenContainer.getChildCount() > 0) {
            return;
        }
        currentScreen = screen;
        toolbar.setTitle(screen.titleRes);
        if (screen.isChild()) {
            toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        } else {
            toolbar.setNavigationIcon(null);
        }
        toolbar.setNavigationContentDescription(R.string.navigate_back);
        bottomNavigation.setVisibility(screen.isChild() ? View.GONE : View.VISIBLE);
        bottomNavigation.getMenu().findItem(screen.menuId).setChecked(true);
        // At the overview the disabled callback leaves Android's default exit behavior intact.
        backCallback.setEnabled(screen != Screen.DASHBOARD);

        RecyclerView oldList = screenContainer.findViewById(R.id.rvTransactions);
        if (oldList != null) {
            oldList.setAdapter(null); // the shared adapter must not keep the removed list alive
        }
        budgetScreen.unbind();
        dashboardScreen.unbind();
        reportScreen.unbind();
        debtScreen.unbind();
        reminderScreen.unbind();
        sharedBudgetScreen.unbind();
        groupScreen.unbind();
        chatScreen.unbind();
        settingsScreen.unbind();
        screenContainer.removeAllViews();
        if (screen == Screen.DASHBOARD) {
            dashboardScreen.bind(getLayoutInflater().inflate(R.layout.screen_dashboard, screenContainer, true));
        } else if (screen == Screen.BUDGET) {
            budgetScreen.bind(getLayoutInflater().inflate(R.layout.screen_budget, screenContainer, true));
        } else if (screen == Screen.REPORT) {
            reportScreen.bind(getLayoutInflater().inflate(R.layout.screen_report, screenContainer, true));
        } else if (screen == Screen.SETTINGS) {
            settingsScreen.bind(getLayoutInflater().inflate(R.layout.screen_settings, screenContainer, true));
        } else if (screen == Screen.DEBT) {
            debtScreen.bind(getLayoutInflater().inflate(R.layout.screen_debt, screenContainer, true));
        } else if (screen == Screen.REMINDER) {
            reminderScreen.bind(getLayoutInflater().inflate(R.layout.screen_reminder, screenContainer, true));
        } else if (screen == Screen.SHARED_BUDGET) {
            sharedBudgetScreen.bind(getLayoutInflater().inflate(R.layout.screen_shared_budget, screenContainer, true));
        } else if (screen == Screen.GROUP) {
            groupScreen.bind(getLayoutInflater().inflate(R.layout.screen_group, screenContainer, true));
        } else if (screen == Screen.CHAT) {
            chatScreen.bind(getLayoutInflater().inflate(R.layout.screen_chat, screenContainer, true));
        } else if (screen == Screen.TRANSACTION) {
            getLayoutInflater().inflate(R.layout.screen_transactions, screenContainer, true);
            RecyclerView list = findViewById(R.id.rvTransactions);
            list.setLayoutManager(new LinearLayoutManager(this));
            list.setAdapter(transactionAdapter);
            findViewById(R.id.fabAddTransaction).setOnClickListener(view ->
                    startActivity(new Intent(this, AddEditTransactionActivity.class)));
            bindTransactionControls();
            renderTransactionState();
        } else if (screen == Screen.MORE) {
            getLayoutInflater().inflate(R.layout.screen_more, screenContainer, true);
            findViewById(R.id.more_categories).setOnClickListener(view ->
                    startActivity(new Intent(this, CategoryActivity.class)));
            bindMoreItem(R.id.more_debt, Screen.DEBT);
            bindMoreItem(R.id.more_reminder, Screen.REMINDER);
            bindMoreItem(R.id.more_shared_budget, Screen.SHARED_BUDGET);
            bindMoreItem(R.id.more_chat, Screen.CHAT);
            bindMoreItem(R.id.more_group, Screen.GROUP);
            bindMoreItem(R.id.more_settings, Screen.SETTINGS);
        } else {
            getLayoutInflater().inflate(R.layout.screen_placeholder, screenContainer, true);
            ((ImageView) findViewById(R.id.screen_icon)).setImageResource(screen.iconRes);
            ((TextView) findViewById(R.id.screen_heading)).setText(screen.headingRes);
            ((TextView) findViewById(R.id.screen_description)).setText(screen.descriptionRes);
            UiStateView stateView = findViewById(R.id.screen_state);
            stateView.showEmpty(getString(screen.emptyTitleRes), getString(screen.emptyMessageRes));
        }
    }

    private void bindTransactionControls() {
        EditText search = findViewById(R.id.edtSearchTransaction);
        search.setText(transactionViewModel.getCurrentFilterState().searchQuery);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
                transactionViewModel.setSearchQuery(text.toString());
            }

            @Override
            public void afterTextChanged(Editable text) {
            }
        });
        findViewById(R.id.btnSortOrder).setOnClickListener(view -> transactionViewModel.toggleSortOrder());
        MaterialButton showHidden = findViewById(R.id.btnShowHidden);
        showHidden.setChecked(transactionViewModel.isShowingHidden());
        showHidden.setOnClickListener(view -> {
            // The click already flipped the button; it follows the view model only once allowed.
            boolean show = showHidden.isChecked();
            showHidden.setChecked(transactionViewModel.isShowingHidden());
            if (!show) {
                transactionViewModel.setShowHidden(false);
            } else if (AppLock.isAvailable(this)) {
                AppLock.confirm(this, R.string.tx_show_hidden_confirm,
                        () -> transactionViewModel.setShowHidden(true), () -> { });
            } else {
                transactionViewModel.setShowHidden(true); // no screen lock on the phone to ask for
            }
        });
        findViewById(R.id.btnOpenFilters).setOnClickListener(view ->
                new TransactionFilterBottomSheet().show(getSupportFragmentManager(), "TransactionFilter"));
        findViewById(R.id.btnClearFilters).setOnClickListener(view -> transactionViewModel.clearFilters());
        findViewById(R.id.btnEmptyClearFilters).setOnClickListener(view -> transactionViewModel.clearFilters());
    }

    /** The summary, filter buttons and empty state of the transactions tab, from the view model's values. */
    private void renderTransactionState() {
        List<TransactionWithDetails> items = transactionViewModel.getDisplayedTransactions().getValue();
        TransactionFilterState state = transactionViewModel.getCurrentFilterState();

        EditText search = findViewById(R.id.edtSearchTransaction);
        if (!search.getText().toString().equals(state.searchQuery)) {
            search.setText(state.searchQuery); // cleared from a button or the filter sheet
        }
        ((MaterialButton) findViewById(R.id.btnSortOrder)).setText(
                state.sortOrder == TransactionFilterState.SortOrder.NEWEST_FIRST
                        ? R.string.tx_sort_newest : R.string.tx_sort_oldest);
        int structured = state.getActiveStructuredFilterCount();
        ((MaterialButton) findViewById(R.id.btnOpenFilters)).setText(structured > 0
                ? getString(R.string.tx_filters_count, structured) : getString(R.string.tx_filters));
        findViewById(R.id.btnClearFilters).setVisibility(state.hasActiveFilters() ? View.VISIBLE : View.GONE);
        ((MaterialButton) findViewById(R.id.btnShowHidden)).setChecked(transactionViewModel.isShowingHidden());
        renderActiveFilters(state);

        if (items == null) {
            return; // still loading
        }
        TransactionSummary summary = TransactionListProcessor.computeSummary(items);
        ((TextView) findViewById(R.id.tvSummaryCount)).setText(getResources().getQuantityString(R.plurals.tx_summary_count, summary.count, summary.count));
        TextView balance = findViewById(R.id.tvSummaryBalance);
        balance.setText((summary.balance < 0 ? "-" : "") + MoneyUtils.formatVND(Math.abs(summary.balance)));
        balance.setTextColor(ContextCompat.getColor(this, summary.balance < 0 ? R.color.expense : R.color.on_surface));
        ((TextView) findViewById(R.id.tvSummaryIncome)).setText("+" + MoneyUtils.formatVND(summary.totalIncome));
        ((TextView) findViewById(R.id.tvSummaryExpense)).setText("-" + MoneyUtils.formatVND(summary.totalExpense));

        boolean empty = items.isEmpty();
        findViewById(R.id.rvTransactions).setVisibility(empty ? View.GONE : View.VISIBLE);
        findViewById(R.id.layoutEmptyState).setVisibility(empty ? View.VISIBLE : View.GONE);
        findViewById(R.id.btnEmptyClearFilters).setVisibility(
                empty && state.hasActiveFilters() ? View.VISIBLE : View.GONE);
        if (empty) {
            UiStateView stateView = findViewById(R.id.uiStateTransactions);
            // Without filters an empty list means no transactions at all.
            stateView.showEmpty(getString(state.hasActiveFilters()
                            ? R.string.tx_no_results_title : R.string.empty_transaction_title),
                    getString(state.hasActiveFilters()
                            ? R.string.tx_no_results_message : R.string.empty_transaction_message));
        }
    }

    /** The filters in use as chips above the list; each chip's x removes only its filter. */
    private void renderActiveFilters(TransactionFilterState state) {
        ChipGroup group = findViewById(R.id.chipGroupActiveFilters);
        group.removeAllViews();
        if (state.dateFilterOption == TransactionFilterState.DateFilterOption.CUSTOM
                && state.customFromMillis != null && state.customToMillis != null) {
            group.addView(activeFilterChip(
                    DateRanges.DAY.format(Instant.ofEpochMilli(state.customFromMillis)) + " - "
                            + DateRanges.DAY.format(Instant.ofEpochMilli(state.customToMillis - 1)),
                    transactionViewModel::clearDateFilter));
        } else if (state.dateFilterOption != TransactionFilterState.DateFilterOption.ALL) {
            group.addView(activeFilterChip(getString(state.dateFilterOption.labelRes),
                    transactionViewModel::clearDateFilter));
        }
        if (state.typeFilter != null) {
            group.addView(activeFilterChip(getString(TransactionType.EXPENSE.equals(state.typeFilter)
                    ? R.string.tx_type_expense : R.string.tx_type_income), transactionViewModel::clearTypeFilter));
        }
        for (CategoryEntity category : categories) {
            if (category.id.equals(state.categoryIdFilter)) {
                group.addView(activeFilterChip(category.name, transactionViewModel::clearCategoryFilter));
            }
        }
        if (state.tagIdFilter != null) {
            TagEntity tag = null;
            for (TagEntity candidate : tags) {
                if (candidate.id.equals(state.tagIdFilter)) {
                    tag = candidate;
                }
            }
            if (tag != null) {
                group.addView(activeFilterChip("#" + tag.name, () -> transactionViewModel.filterByTag(null)));
            } else if (tagsLoaded) {
                transactionViewModel.filterByTag(null); // the filtered tag was deleted
            }
        }
        findViewById(R.id.activeFiltersBar).setVisibility(group.getChildCount() > 0 ? View.VISIBLE : View.GONE);
    }

    private Chip activeFilterChip(String text, Runnable remove) {
        Chip chip = new Chip(this);
        chip.setText(text);
        chip.setCloseIconVisible(true);
        chip.setCloseIconContentDescription(getString(R.string.tx_remove_filter, text));
        chip.setOnCloseIconClickListener(view -> remove.run());
        return chip;
    }

    private void bindMoreItem(int viewId, Screen screen) {
        findViewById(viewId).setOnClickListener(view -> showScreen(screen));
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (!isChangingConfigurations()) {
            transactionViewModel.setShowHidden(false); // leaving the app hides private transactions again
        }
    }

    /**
     * A new language arrives here instead of the system relaunching the screen, which flashes black.
     * recreate() rebuilds it in the new language but keeps the window, so the old screen stays until the new one draws.
     */
    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        recreate();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        outState.putString(KEY_SCREEN, currentScreen.name());
        super.onSaveInstanceState(outState);
    }
}

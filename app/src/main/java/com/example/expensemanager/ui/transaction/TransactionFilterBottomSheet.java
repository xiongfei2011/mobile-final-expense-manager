package com.example.expensemanager.ui.transaction;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.util.Pair;
import androidx.lifecycle.ViewModelProvider;

import com.example.expensemanager.R;
import com.example.expensemanager.ui.tag.TagViewModel;
import com.example.expensemanager.data.model.CategoryEntity;
import com.example.expensemanager.data.model.TagEntity;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.util.DateRanges;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.datepicker.MaterialDatePicker;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class TransactionFilterBottomSheet extends BottomSheetDialogFragment {

    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private TransactionViewModel transactionViewModel;

    private TransactionFilterState.DateFilterOption draftDateOption =
            TransactionFilterState.DateFilterOption.ALL;
    @Nullable
    private Long draftCustomFromMillis;
    @Nullable
    private Long draftCustomToMillis;
    @Nullable
    private String draftTypeFilter;
    @Nullable
    private String draftCategoryId;
    @Nullable
    private String draftTagId;

    private List<CategoryEntity> allCategories = new ArrayList<>();
    private ChipGroup chipGroupDate;
    private ChipGroup chipGroupType;
    private ChipGroup chipGroupCategory;
    private TextView tvCustomDateRange;
    private boolean updatingDateChipsProgrammatically = false;

    /** Opens fully: the Apply and Reset buttons sit at the end of a long sheet. */
    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() instanceof BottomSheetDialog) {
            BottomSheetBehavior<?> behavior = ((BottomSheetDialog) getDialog()).getBehavior();
            behavior.setSkipCollapsed(true);
            behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
        }
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.bottom_sheet_transaction_filter, container, false);

        transactionViewModel = new ViewModelProvider(requireActivity()).get(TransactionViewModel.class);

        TransactionFilterState current = transactionViewModel.getCurrentFilterState();
        draftDateOption = current.dateFilterOption;
        draftCustomFromMillis = current.customFromMillis;
        draftCustomToMillis = current.customToMillis;
        draftTypeFilter = current.typeFilter;
        draftCategoryId = current.categoryIdFilter;
        draftTagId = current.tagIdFilter;

        chipGroupDate = view.findViewById(R.id.chipGroupFilterDate);
        chipGroupType = view.findViewById(R.id.chipGroupFilterType);
        chipGroupCategory = view.findViewById(R.id.chipGroupFilterCategory);
        tvCustomDateRange = view.findViewById(R.id.tvCustomDateRange);
        MaterialButton btnReset = view.findViewById(R.id.btnFilterReset);
        MaterialButton btnApply = view.findViewById(R.id.btnFilterApply);

        setupDateChips(view);
        setupTypeChips();

        transactionViewModel.getAllCategories().observe(getViewLifecycleOwner(), categories -> {
            allCategories = categories != null ? categories : new ArrayList<>();
            renderCategoryChips();
        });
        ChipGroup chipGroupTag = view.findViewById(R.id.chipGroupFilterTag);
        new ViewModelProvider(requireActivity()).get(TagViewModel.class).getAllTags()
                .observe(getViewLifecycleOwner(), tags -> renderTagChips(chipGroupTag, tags));

        btnReset.setOnClickListener(v -> {
            transactionViewModel.clearFilters();
            dismiss();
        });

        btnApply.setOnClickListener(v -> {
            transactionViewModel.applyDialogFilters(
                    draftDateOption,
                    draftCustomFromMillis,
                    draftCustomToMillis,
                    draftTypeFilter,
                    draftCategoryId,
                    draftTagId);
            dismiss();
        });

        return view;
    }

    private void setupDateChips(View root) {
        selectDateChipForState();
        updateCustomDateLabel();

        Chip chipCustom = root.findViewById(R.id.chipDateCustom);
        chipCustom.setOnClickListener(v -> showCustomDateRangePicker());

        chipGroupDate.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (updatingDateChipsProgrammatically || checkedIds.isEmpty()) {
                return;
            }
            int id = checkedIds.get(0);
            if (id == R.id.chipDateAll) {
                draftDateOption = TransactionFilterState.DateFilterOption.ALL;
                draftCustomFromMillis = null;
                draftCustomToMillis = null;
            } else if (id == R.id.chipDateToday) {
                draftDateOption = TransactionFilterState.DateFilterOption.TODAY;
                draftCustomFromMillis = null;
                draftCustomToMillis = null;
            } else if (id == R.id.chipDateWeek) {
                draftDateOption = TransactionFilterState.DateFilterOption.THIS_WEEK;
                draftCustomFromMillis = null;
                draftCustomToMillis = null;
            } else if (id == R.id.chipDateMonth) {
                draftDateOption = TransactionFilterState.DateFilterOption.THIS_MONTH;
                draftCustomFromMillis = null;
                draftCustomToMillis = null;
            }
            updateCustomDateLabel();
        });
    }

    private void selectDateChipForState() {
        updatingDateChipsProgrammatically = true;
        int chipId;
        switch (draftDateOption) {
            case TODAY:
                chipId = R.id.chipDateToday;
                break;
            case THIS_WEEK:
                chipId = R.id.chipDateWeek;
                break;
            case THIS_MONTH:
                chipId = R.id.chipDateMonth;
                break;
            case CUSTOM:
                chipId = R.id.chipDateCustom;
                break;
            case ALL:
            default:
                chipId = R.id.chipDateAll;
                break;
        }
        chipGroupDate.check(chipId);
        updatingDateChipsProgrammatically = false;
    }

    private void showCustomDateRangePicker() {
        MaterialDatePicker<Pair<Long, Long>> picker = MaterialDatePicker.Builder.dateRangePicker()
                .setTitleText(R.string.tx_filter_pick_range)
                .build();

        picker.addOnPositiveButtonClickListener(selection -> {
            if (selection.first == null || selection.second == null) {
                return;
            }
            LocalDate startDate = Instant.ofEpochMilli(selection.first)
                    .atZone(ZoneOffset.UTC)
                    .toLocalDate();
            LocalDate endDate = Instant.ofEpochMilli(selection.second)
                    .atZone(ZoneOffset.UTC)
                    .toLocalDate();
            if (endDate.isBefore(startDate)) {
                LocalDate tmp = startDate;
                startDate = endDate;
                endDate = tmp;
            }
            draftDateOption = TransactionFilterState.DateFilterOption.CUSTOM;
            draftCustomFromMillis = startDate.atStartOfDay(DateRanges.ZONE).toInstant().toEpochMilli();
            draftCustomToMillis = endDate.plusDays(1).atStartOfDay(DateRanges.ZONE).toInstant().toEpochMilli();
            selectDateChipForState();
            updateCustomDateLabel();
        });

        picker.addOnCancelListener(dialog -> selectDateChipForState());
        picker.addOnNegativeButtonClickListener(v -> selectDateChipForState());

        picker.show(getParentFragmentManager(), "DateRangePicker");
    }

    private void updateCustomDateLabel() {
        if (draftDateOption == TransactionFilterState.DateFilterOption.CUSTOM
                && draftCustomFromMillis != null
                && draftCustomToMillis != null) {
            LocalDate start = Instant.ofEpochMilli(draftCustomFromMillis)
                    .atZone(DateRanges.ZONE)
                    .toLocalDate();
            LocalDate endInclusive = Instant.ofEpochMilli(draftCustomToMillis - 1)
                    .atZone(DateRanges.ZONE)
                    .toLocalDate();
            tvCustomDateRange.setText(getString(R.string.tx_filter_range,
                    SHORT_DATE.format(start), SHORT_DATE.format(endInclusive)));
            tvCustomDateRange.setVisibility(View.VISIBLE);
        } else {
            tvCustomDateRange.setVisibility(View.GONE);
        }
    }

    private void setupTypeChips() {
        if (TransactionType.EXPENSE.equals(draftTypeFilter)) {
            chipGroupType.check(R.id.chipTypeExpense);
        } else if (TransactionType.INCOME.equals(draftTypeFilter)) {
            chipGroupType.check(R.id.chipTypeIncome);
        } else {
            chipGroupType.check(R.id.chipTypeAll);
        }

        chipGroupType.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            int id = checkedIds.get(0);
            if (id == R.id.chipTypeExpense) {
                draftTypeFilter = TransactionType.EXPENSE;
            } else if (id == R.id.chipTypeIncome) {
                draftTypeFilter = TransactionType.INCOME;
            } else {
                draftTypeFilter = null;
            }
            validateSelectedCategoryForType();
            renderCategoryChips();
        });
    }

    private void validateSelectedCategoryForType() {
        if (draftCategoryId == null || draftTypeFilter == null) {
            return;
        }
        for (CategoryEntity c : allCategories) {
            if (c.id.equals(draftCategoryId) && draftTypeFilter.equals(c.type)) {
                return;
            }
        }
        draftCategoryId = null;
    }

    private void renderCategoryChips() {
        chipGroupCategory.removeAllViews();

        Chip allChip = createFilterChip(getString(R.string.tx_filter_all_categories));
        int allChipId = View.generateViewId();
        allChip.setId(allChipId);
        allChip.setOnClickListener(v -> draftCategoryId = null);
        chipGroupCategory.addView(allChip);

        int chipIdToSelect = allChipId;

        for (CategoryEntity category : allCategories) {
            if (draftTypeFilter != null && !draftTypeFilter.equals(category.type)) {
                continue;
            }
            Chip chip = createFilterChip(category.name);
            int chipId = View.generateViewId();
            chip.setId(chipId);
            chip.setOnClickListener(v -> draftCategoryId = category.id);
            chipGroupCategory.addView(chip);

            if (category.id.equals(draftCategoryId)) {
                chipIdToSelect = chipId;
            }
        }

        chipGroupCategory.check(chipIdToSelect);
    }

    private void renderTagChips(ChipGroup group, List<TagEntity> tags) {
        group.removeAllViews();
        Chip allChip = createFilterChip(getString(R.string.tx_filter_all_tags));
        allChip.setId(View.generateViewId());
        allChip.setOnClickListener(v -> draftTagId = null);
        group.addView(allChip);
        int chipIdToSelect = allChip.getId();
        for (TagEntity tag : tags) {
            Chip chip = createFilterChip("#" + tag.name);
            chip.setId(View.generateViewId());
            chip.setOnClickListener(v -> draftTagId = tag.id);
            group.addView(chip);
            if (tag.id.equals(draftTagId)) {
                chipIdToSelect = chip.getId();
            }
        }
        if (chipIdToSelect == allChip.getId()) {
            draftTagId = null; // the chosen tag was deleted
        }
        group.check(chipIdToSelect);
    }

    private Chip createFilterChip(String text) {
        Chip chip = new Chip(requireContext());
        chip.setText(text);
        chip.setCheckable(true);
        return chip;
    }
}

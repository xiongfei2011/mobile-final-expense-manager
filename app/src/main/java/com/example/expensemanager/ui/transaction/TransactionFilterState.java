package com.example.expensemanager.ui.transaction;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.expensemanager.R;

import java.util.Objects;

/**
 * Immutable filter and sort criteria for the transaction list.
 */
public final class TransactionFilterState {

    public enum DateFilterOption {
        ALL(R.string.tx_filter_date_all),
        TODAY(R.string.tx_filter_date_today),
        THIS_WEEK(R.string.tx_filter_date_week),
        THIS_MONTH(R.string.tx_filter_date_month),
        CUSTOM(R.string.tx_filter_date_custom);

        @StringRes
        public final int labelRes;

        DateFilterOption(@StringRes int labelRes) {
            this.labelRes = labelRes;
        }
    }

    public enum SortOrder { NEWEST_FIRST, OLDEST_FIRST }

    @NonNull
    public final String searchQuery;
    @Nullable
    public final String typeFilter;
    @Nullable
    public final String categoryIdFilter;
    @Nullable
    public final String tagIdFilter;
    @NonNull
    public final DateFilterOption dateFilterOption;
    @Nullable
    public final Long customFromMillis;
    @Nullable
    public final Long customToMillis;
    @NonNull
    public final SortOrder sortOrder;

    public TransactionFilterState() {
        this("", null, null, null, DateFilterOption.ALL, null, null, SortOrder.NEWEST_FIRST);
    }

    public TransactionFilterState(
            @NonNull String searchQuery,
            @Nullable String typeFilter,
            @Nullable String categoryIdFilter,
            @Nullable String tagIdFilter,
            @NonNull DateFilterOption dateFilterOption,
            @Nullable Long customFromMillis,
            @Nullable Long customToMillis,
            @NonNull SortOrder sortOrder) {
        this.searchQuery = searchQuery == null ? "" : searchQuery;
        this.typeFilter = typeFilter;
        this.categoryIdFilter = categoryIdFilter;
        this.tagIdFilter = tagIdFilter;
        this.dateFilterOption = dateFilterOption == null ? DateFilterOption.ALL : dateFilterOption;
        this.customFromMillis = customFromMillis;
        this.customToMillis = customToMillis;
        this.sortOrder = sortOrder == null ? SortOrder.NEWEST_FIRST : sortOrder;
    }

    public boolean hasActiveFilters() {
        return !searchQuery.trim().isEmpty()
                || typeFilter != null
                || categoryIdFilter != null
                || tagIdFilter != null
                || dateFilterOption != DateFilterOption.ALL;
    }

    /** Counts structured filters (excluding the search box) for the filter button badge. */
    public int getActiveStructuredFilterCount() {
        int count = 0;
        if (dateFilterOption != DateFilterOption.ALL) count++;
        if (typeFilter != null) count++;
        if (categoryIdFilter != null) count++;
        if (tagIdFilter != null) count++;
        return count;
    }

    public TransactionFilterState withSearchQuery(@NonNull String query) {
        return new TransactionFilterState(
                query, typeFilter, categoryIdFilter, tagIdFilter,
                dateFilterOption, customFromMillis, customToMillis, sortOrder);
    }

    public TransactionFilterState withTagId(@Nullable String tagId) {
        return new TransactionFilterState(
                searchQuery, typeFilter, categoryIdFilter, tagId,
                dateFilterOption, customFromMillis, customToMillis, sortOrder);
    }

    public TransactionFilterState withSortOrder(@NonNull SortOrder order) {
        return new TransactionFilterState(
                searchQuery, typeFilter, categoryIdFilter, tagIdFilter,
                dateFilterOption, customFromMillis, customToMillis, order);
    }

    public TransactionFilterState withDialogFilters(
            @NonNull DateFilterOption dateOption,
            @Nullable Long fromMillis,
            @Nullable Long toMillis,
            @Nullable String type,
            @Nullable String categoryId) {
        return new TransactionFilterState(
                searchQuery, type, categoryId, tagIdFilter,
                dateOption, fromMillis, toMillis, sortOrder);
    }

    public TransactionFilterState resetFilters() {
        return new TransactionFilterState(
                "", null, null, null,
                DateFilterOption.ALL, null, null, sortOrder);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TransactionFilterState)) return false;
        TransactionFilterState that = (TransactionFilterState) o;
        return Objects.equals(searchQuery, that.searchQuery)
                && Objects.equals(typeFilter, that.typeFilter)
                && Objects.equals(categoryIdFilter, that.categoryIdFilter)
                && Objects.equals(tagIdFilter, that.tagIdFilter)
                && dateFilterOption == that.dateFilterOption
                && Objects.equals(customFromMillis, that.customFromMillis)
                && Objects.equals(customToMillis, that.customToMillis)
                && sortOrder == that.sortOrder;
    }

    @Override
    public int hashCode() {
        return Objects.hash(searchQuery, typeFilter, categoryIdFilter, tagIdFilter,
                dateFilterOption, customFromMillis, customToMillis, sortOrder);
    }
}

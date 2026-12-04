package com.example.expensemanager.ui.transaction;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

/**
 * Immutable filter and sort criteria for the transaction list.
 */
public final class TransactionFilterState {

    public enum DateFilterOption {
        ALL("Tất cả thời gian"),
        TODAY("Hôm nay"),
        THIS_WEEK("Tuần này"),
        THIS_MONTH("Tháng này"),
        CUSTOM("Khoảng ngày");

        private final String label;

        DateFilterOption(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public enum SortOrder {
        NEWEST_FIRST("Mới nhất trước"),
        OLDEST_FIRST("Cũ nhất trước");

        private final String label;

        SortOrder(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    @NonNull
    public final String searchQuery;
    @Nullable
    public final String typeFilter;
    @Nullable
    public final Long categoryIdFilter;
    @Nullable
    public final Long tagIdFilter;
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
            @Nullable Long categoryIdFilter,
            @Nullable Long tagIdFilter,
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

    public TransactionFilterState withTagId(@Nullable Long tagId) {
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
            @Nullable Long categoryId) {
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

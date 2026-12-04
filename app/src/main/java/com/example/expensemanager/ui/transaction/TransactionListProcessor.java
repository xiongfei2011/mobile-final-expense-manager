package com.example.expensemanager.ui.transaction;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.expensemanager.data.local.entity.Tag;
import com.example.expensemanager.data.local.entity.Transaction;
import com.example.expensemanager.data.local.entity.TransactionWithDetails;
import com.example.expensemanager.util.Constants;
import com.example.expensemanager.util.DateRanges;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Pure filtering, sorting, and summary aggregation for {@link TransactionWithDetails}.
 */
public final class TransactionListProcessor {

    private TransactionListProcessor() {
    }

    @NonNull
    public static List<TransactionWithDetails> filterAndSort(
            @Nullable List<TransactionWithDetails> source,
            @NonNull TransactionFilterState state,
            @NonNull LocalDate today) {
        if (source == null || source.isEmpty()) {
            return Collections.emptyList();
        }

        String normalizedQuery = state.searchQuery.trim().toLowerCase(Locale.ROOT);
        DateRanges.Range dateRange = resolveDateRange(state, today);

        List<TransactionWithDetails> filtered = new ArrayList<>();
        for (TransactionWithDetails item : source) {
            if (item == null || item.transaction == null) {
                continue;
            }
            if (matchesFilters(item, normalizedQuery, dateRange, state)) {
                filtered.add(item);
            }
        }

        Comparator<TransactionWithDetails> comparator = buildComparator(state.sortOrder);
        filtered.sort(comparator);
        return filtered;
    }

    @NonNull
    public static TransactionSummary computeSummary(@Nullable List<TransactionWithDetails> items) {
        if (items == null || items.isEmpty()) {
            return new TransactionSummary(0d, 0d, 0);
        }
        double income = 0d;
        double expense = 0d;
        for (TransactionWithDetails item : items) {
            if (item == null || item.transaction == null) {
                continue;
            }
            if (Constants.TYPE_INCOME.equals(item.transaction.type)) {
                income += item.transaction.amount;
            } else {
                expense += item.transaction.amount;
            }
        }
        return new TransactionSummary(income, expense, items.size());
    }

    @Nullable
    public static DateRanges.Range resolveDateRange(
            @NonNull TransactionFilterState state,
            @NonNull LocalDate today) {
        switch (state.dateFilterOption) {
            case TODAY:
                return DateRanges.day(today);
            case THIS_WEEK:
                return DateRanges.week(today);
            case THIS_MONTH:
                return DateRanges.month(YearMonth.from(today));
            case CUSTOM:
                if (state.customFromMillis != null && state.customToMillis != null) {
                    return new DateRanges.Range(state.customFromMillis, state.customToMillis);
                }
                return null;
            case ALL:
            default:
                return null;
        }
    }

    private static boolean matchesFilters(
            @NonNull TransactionWithDetails item,
            @NonNull String normalizedQuery,
            @Nullable DateRanges.Range dateRange,
            @NonNull TransactionFilterState state) {
        Transaction tx = item.transaction;

        if (state.typeFilter != null && !state.typeFilter.equals(tx.type)) {
            return false;
        }

        if (state.categoryIdFilter != null && tx.categoryId != state.categoryIdFilter) {
            return false;
        }

        if (state.tagIdFilter != null && !hasTag(item.tags, state.tagIdFilter)) {
            return false;
        }

        if (dateRange != null && !dateRange.contains(tx.timestamp)) {
            return false;
        }

        if (!normalizedQuery.isEmpty() && !matchesSearch(item, normalizedQuery)) {
            return false;
        }

        return true;
    }

    private static boolean hasTag(@Nullable List<Tag> tags, long tagId) {
        if (tags == null) {
            return false;
        }
        for (Tag tag : tags) {
            if (tag != null && tag.id == tagId) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesSearch(
            @NonNull TransactionWithDetails item,
            @NonNull String normalizedQuery) {
        String note = item.transaction.note;
        if (note != null && note.toLowerCase(Locale.ROOT).contains(normalizedQuery)) {
            return true;
        }
        if (item.category != null && item.category.name != null
                && item.category.name.toLowerCase(Locale.ROOT).contains(normalizedQuery)) {
            return true;
        }
        return false;
    }

    private static Comparator<TransactionWithDetails> buildComparator(
            @NonNull TransactionFilterState.SortOrder sortOrder) {
        return (a, b) -> {
            int timeCmp = Long.compare(a.transaction.timestamp, b.transaction.timestamp);
            int idCmp = Long.compare(a.transaction.id, b.transaction.id);
            int ascResult = timeCmp != 0 ? timeCmp : idCmp;
            return sortOrder == TransactionFilterState.SortOrder.OLDEST_FIRST
                    ? ascResult
                    : -ascResult;
        };
    }
}

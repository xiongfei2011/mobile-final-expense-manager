package com.example.expensemanager.ui.transaction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.expensemanager.data.local.entity.Category;
import com.example.expensemanager.data.local.entity.Tag;
import com.example.expensemanager.data.local.entity.Transaction;
import com.example.expensemanager.data.local.entity.TransactionWithDetails;
import com.example.expensemanager.util.Constants;
import com.example.expensemanager.util.DateRanges;

import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class TransactionListProcessorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 4);

    private TransactionWithDetails makeTx(
            long id,
            double amount,
            String note,
            LocalDateTime time,
            long categoryId,
            String categoryName,
            String type,
            Tag... tags) {
        long millis = time.atZone(DateRanges.ZONE).toInstant().toEpochMilli();
        Transaction tx = new Transaction(amount, note, millis, categoryId, type);
        tx.id = id;

        Category cat = new Category(categoryName, type, true);
        cat.id = categoryId;

        TransactionWithDetails details = new TransactionWithDetails();
        details.transaction = tx;
        details.category = cat;
        details.tags = Arrays.asList(tags);
        return details;
    }

    private Tag makeTag(long id, String name) {
        Tag tag = new Tag(name);
        tag.id = id;
        return tag;
    }

    @Test
    public void sortsNewestFirstAndOldestFirst() {
        TransactionWithDetails t1 = makeTx(1, 50_000, "Sáng", TODAY.atTime(8, 0), 1, "Ăn uống", Constants.TYPE_EXPENSE);
        TransactionWithDetails t2 = makeTx(2, 100_000, "Trưa", TODAY.atTime(12, 0), 1, "Ăn uống", Constants.TYPE_EXPENSE);
        TransactionWithDetails t3 = makeTx(3, 200_000, "Hôm qua", TODAY.minusDays(1).atTime(20, 0), 2, "Di chuyển", Constants.TYPE_EXPENSE);
        List<TransactionWithDetails> source = Arrays.asList(t1, t3, t2);

        List<TransactionWithDetails> newest = TransactionListProcessor.filterAndSort(
                source, new TransactionFilterState(), TODAY);
        assertEquals(Arrays.asList(2L, 1L, 3L), Arrays.asList(
                newest.get(0).transaction.id,
                newest.get(1).transaction.id,
                newest.get(2).transaction.id));

        TransactionFilterState oldestState = new TransactionFilterState()
                .withSortOrder(TransactionFilterState.SortOrder.OLDEST_FIRST);
        List<TransactionWithDetails> oldest = TransactionListProcessor.filterAndSort(source, oldestState, TODAY);
        assertEquals(Arrays.asList(3L, 1L, 2L), Arrays.asList(
                oldest.get(0).transaction.id,
                oldest.get(1).transaction.id,
                oldest.get(2).transaction.id));
    }

    @Test
    public void searchesByNoteAndCategoryCaseInsensitively() {
        TransactionWithDetails t1 = makeTx(1, 30_000, "Cà phê sữa đá", TODAY.atTime(9, 0), 1, "Ăn uống", Constants.TYPE_EXPENSE);
        TransactionWithDetails t2 = makeTx(2, 5_000_000, "Lương tháng 12", TODAY.atTime(10, 0), 6, "Lương", Constants.TYPE_INCOME);

        TransactionFilterState noteSearch = new TransactionFilterState().withSearchQuery("  cà phê  ");
        List<TransactionWithDetails> resultNote = TransactionListProcessor.filterAndSort(
                Arrays.asList(t1, t2), noteSearch, TODAY);
        assertEquals(1, resultNote.size());
        assertEquals(1L, resultNote.get(0).transaction.id);

        TransactionFilterState categorySearch = new TransactionFilterState().withSearchQuery("LƯƠNG");
        List<TransactionWithDetails> resultCat = TransactionListProcessor.filterAndSort(
                Arrays.asList(t1, t2), categorySearch, TODAY);
        assertEquals(1, resultCat.size());
        assertEquals(2L, resultCat.get(0).transaction.id);
    }

    @Test
    public void combinesDateTypeCategoryTagFiltersAndResetsCleanly() {
        Tag workTag = makeTag(10, "Công việc");
        Tag personalTag = makeTag(11, "Cá nhân");

        TransactionWithDetails todayFoodWork = makeTx(
                1, 50_000, "Ăn trưa với khách", TODAY.atTime(12, 30), 1, "Ăn uống", Constants.TYPE_EXPENSE, workTag);
        TransactionWithDetails todayFoodPersonal = makeTx(
                2, 35_000, "Trà sữa", TODAY.atTime(15, 0), 1, "Ăn uống", Constants.TYPE_EXPENSE, personalTag);
        TransactionWithDetails lastMonthFoodWork = makeTx(
                3, 80_000, "Ăn tối tháng trước", TODAY.minusMonths(1).atTime(19, 0), 1, "Ăn uống", Constants.TYPE_EXPENSE, workTag);
        TransactionWithDetails todaySalary = makeTx(
                4, 10_000_000, "Thưởng dự án", TODAY.atTime(16, 0), 6, "Lương", Constants.TYPE_INCOME, workTag);

        List<TransactionWithDetails> all = Arrays.asList(todayFoodWork, todayFoodPersonal, lastMonthFoodWork, todaySalary);

        TransactionFilterState combined = new TransactionFilterState()
                .withDialogFilters(
                        TransactionFilterState.DateFilterOption.TODAY,
                        null,
                        null,
                        Constants.TYPE_EXPENSE,
                        1L)
                .withTagId(10L)
                .withSearchQuery("khách");

        assertTrue(combined.hasActiveFilters());
        List<TransactionWithDetails> filtered = TransactionListProcessor.filterAndSort(all, combined, TODAY);
        assertEquals(1, filtered.size());
        assertEquals(1L, filtered.get(0).transaction.id);

        TransactionFilterState cleared = combined.resetFilters();
        assertFalse(cleared.hasActiveFilters());
        List<TransactionWithDetails> restored = TransactionListProcessor.filterAndSort(all, cleared, TODAY);
        assertEquals(4, restored.size());
    }

    @Test
    public void computesSummaryTotalsCorrectly() {
        TransactionWithDetails expense = makeTx(1, 150_000, "Mua đồ", TODAY.atTime(10, 0), 3, "Mua sắm", Constants.TYPE_EXPENSE);
        TransactionWithDetails income = makeTx(2, 500_000, "Thưởng", TODAY.atTime(11, 0), 7, "Thưởng", Constants.TYPE_INCOME);

        TransactionSummary summary = TransactionListProcessor.computeSummary(Arrays.asList(expense, income));
        assertEquals(500_000d, summary.totalIncome, 0.001);
        assertEquals(150_000d, summary.totalExpense, 0.001);
        assertEquals(350_000d, summary.balance, 0.001);
        assertEquals(2, summary.count);

        TransactionSummary emptySummary = TransactionListProcessor.computeSummary(Collections.emptyList());
        assertEquals(0d, emptySummary.totalIncome, 0.001);
        assertEquals(0d, emptySummary.totalExpense, 0.001);
        assertEquals(0d, emptySummary.balance, 0.001);
        assertEquals(0, emptySummary.count);
    }
}

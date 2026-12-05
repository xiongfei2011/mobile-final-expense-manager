package com.example.expensemanager.ui.transaction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.expensemanager.data.model.CategoryEntity;
import com.example.expensemanager.data.model.TagEntity;
import com.example.expensemanager.data.model.TransactionEntity;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.data.model.TransactionWithDetails;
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
            long amountVnd,
            String note,
            LocalDateTime time,
            long categoryId,
            String categoryName,
            String type,
            TagEntity... tags) {
        TransactionEntity tx = new TransactionEntity();
        tx.id = String.valueOf(id);
        tx.amount = amountVnd;
        tx.amountVnd = amountVnd;
        tx.note = note;
        tx.date = time.atZone(DateRanges.ZONE).toInstant().toEpochMilli();
        tx.categoryId = String.valueOf(categoryId);
        tx.type = type;

        CategoryEntity cat = new CategoryEntity();
        cat.id = tx.categoryId;
        cat.name = categoryName;
        cat.type = type;

        TransactionWithDetails details = new TransactionWithDetails();
        details.transaction = tx;
        details.category = cat;
        details.tags = Arrays.asList(tags);
        return details;
    }

    private TagEntity makeTag(long id, String name) {
        TagEntity tag = new TagEntity();
        tag.id = String.valueOf(id);
        tag.name = name;
        return tag;
    }

    @Test
    public void sortsNewestFirstAndOldestFirst() {
        TransactionWithDetails t1 = makeTx(1, 50_000, "Sáng", TODAY.atTime(8, 0), 1, "Ăn uống", TransactionType.EXPENSE);
        TransactionWithDetails t2 = makeTx(2, 100_000, "Trưa", TODAY.atTime(12, 0), 1, "Ăn uống", TransactionType.EXPENSE);
        TransactionWithDetails t3 = makeTx(3, 200_000, "Hôm qua", TODAY.minusDays(1).atTime(20, 0), 2, "Di chuyển", TransactionType.EXPENSE);
        List<TransactionWithDetails> source = Arrays.asList(t1, t3, t2);

        List<TransactionWithDetails> newest = TransactionListProcessor.filterAndSort(
                source, new TransactionFilterState(), TODAY);
        assertEquals(Arrays.asList("2", "1", "3"), Arrays.asList(
                newest.get(0).transaction.id,
                newest.get(1).transaction.id,
                newest.get(2).transaction.id));

        TransactionFilterState oldestState = new TransactionFilterState()
                .withSortOrder(TransactionFilterState.SortOrder.OLDEST_FIRST);
        List<TransactionWithDetails> oldest = TransactionListProcessor.filterAndSort(source, oldestState, TODAY);
        assertEquals(Arrays.asList("3", "1", "2"), Arrays.asList(
                oldest.get(0).transaction.id,
                oldest.get(1).transaction.id,
                oldest.get(2).transaction.id));
    }

    @Test
    public void searchesByNoteAndCategoryCaseInsensitively() {
        TransactionWithDetails t1 = makeTx(1, 30_000, "Cà phê sữa đá", TODAY.atTime(9, 0), 1, "Ăn uống", TransactionType.EXPENSE);
        TransactionWithDetails t2 = makeTx(2, 5_000_000, "Lương tháng 12", TODAY.atTime(10, 0), 6, "Lương", TransactionType.INCOME);

        TransactionFilterState noteSearch = new TransactionFilterState().withSearchQuery("  cà phê  ");
        List<TransactionWithDetails> resultNote = TransactionListProcessor.filterAndSort(
                Arrays.asList(t1, t2), noteSearch, TODAY);
        assertEquals(1, resultNote.size());
        assertEquals("1", resultNote.get(0).transaction.id);

        TransactionFilterState categorySearch = new TransactionFilterState().withSearchQuery("LƯƠNG");
        List<TransactionWithDetails> resultCat = TransactionListProcessor.filterAndSort(
                Arrays.asList(t1, t2), categorySearch, TODAY);
        assertEquals(1, resultCat.size());
        assertEquals("2", resultCat.get(0).transaction.id);
    }

    @Test
    public void combinesDateTypeCategoryTagFiltersAndResetsCleanly() {
        TagEntity workTag = makeTag(10, "Công việc");
        TagEntity personalTag = makeTag(11, "Cá nhân");

        TransactionWithDetails todayFoodWork = makeTx(
                1, 50_000, "Ăn trưa với khách", TODAY.atTime(12, 30), 1, "Ăn uống", TransactionType.EXPENSE, workTag);
        TransactionWithDetails todayFoodPersonal = makeTx(
                2, 35_000, "Trà sữa", TODAY.atTime(15, 0), 1, "Ăn uống", TransactionType.EXPENSE, personalTag);
        TransactionWithDetails lastMonthFoodWork = makeTx(
                3, 80_000, "Ăn tối tháng trước", TODAY.minusMonths(1).atTime(19, 0), 1, "Ăn uống", TransactionType.EXPENSE, workTag);
        TransactionWithDetails todaySalary = makeTx(
                4, 10_000_000, "Thưởng dự án", TODAY.atTime(16, 0), 6, "Lương", TransactionType.INCOME, workTag);

        List<TransactionWithDetails> all = Arrays.asList(todayFoodWork, todayFoodPersonal, lastMonthFoodWork, todaySalary);

        TransactionFilterState combined = new TransactionFilterState()
                .withDialogFilters(
                        TransactionFilterState.DateFilterOption.TODAY,
                        null,
                        null,
                        TransactionType.EXPENSE,
                        "1")
                .withTagId("10")
                .withSearchQuery("khách");

        assertTrue(combined.hasActiveFilters());
        List<TransactionWithDetails> filtered = TransactionListProcessor.filterAndSort(all, combined, TODAY);
        assertEquals(1, filtered.size());
        assertEquals("1", filtered.get(0).transaction.id);

        TransactionFilterState cleared = combined.resetFilters();
        assertFalse(cleared.hasActiveFilters());
        List<TransactionWithDetails> restored = TransactionListProcessor.filterAndSort(all, cleared, TODAY);
        assertEquals(4, restored.size());
    }

    @Test
    public void computesSummaryTotalsCorrectly() {
        TransactionWithDetails expense = makeTx(1, 150_000, "Mua đồ", TODAY.atTime(10, 0), 3, "Mua sắm", TransactionType.EXPENSE);
        TransactionWithDetails income = makeTx(2, 500_000, "Thưởng", TODAY.atTime(11, 0), 7, "Thưởng", TransactionType.INCOME);

        TransactionSummary summary = TransactionListProcessor.computeSummary(Arrays.asList(expense, income));
        assertEquals(500_000, summary.totalIncome);
        assertEquals(150_000, summary.totalExpense);
        assertEquals(350_000, summary.balance);
        assertEquals(2, summary.count);

        TransactionSummary emptySummary = TransactionListProcessor.computeSummary(Collections.emptyList());
        assertEquals(0, emptySummary.totalIncome);
        assertEquals(0, emptySummary.totalExpense);
        assertEquals(0, emptySummary.balance);
        assertEquals(0, emptySummary.count);
    }
}

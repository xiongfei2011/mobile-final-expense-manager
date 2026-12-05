package com.example.expensemanager.ui.report;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.expensemanager.data.model.ReportRow;
import com.example.expensemanager.data.model.TransactionType;

import org.junit.Test;

import java.time.Instant;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class MonthReportTest {
    private static final YearMonth NOVEMBER = YearMonth.of(2026, 11);
    // 23:30 on 31 Oct in Vietnam is still October, even though it is 16:30 UTC.
    private static final long OCT_31_LATE = Instant.parse("2026-10-31T16:30:00Z").toEpochMilli();
    // 00:30 on 1 Nov in Vietnam is 17:30 UTC on 31 Oct.
    private static final long NOV_1_EARLY = Instant.parse("2026-10-31T17:30:00Z").toEpochMilli();
    private static final long NOV_15 = Instant.parse("2026-11-15T05:00:00Z").toEpochMilli();
    private static final long MAY_10 = Instant.parse("2026-05-10T05:00:00Z").toEpochMilli();

    @Test
    public void monthTotalsDaysCategoriesAndComparisonUseVietnamTime() {
        MonthReport report = new MonthReport(NOVEMBER, Arrays.asList(
                row(TransactionType.EXPENSE, "Ăn uống", 100_000, NOV_1_EARLY, false),
                row(TransactionType.EXPENSE, "Đi lại", 300_000, NOV_15, false),
                row(TransactionType.EXPENSE, "Ăn uống", 50_000, NOV_15, true),
                row(TransactionType.INCOME, "Lương", 10_000_000, NOV_15, false),
                row(TransactionType.EXPENSE, "Ăn uống", 70_000, OCT_31_LATE, false),
                row(TransactionType.EXPENSE, "Ăn uống", 999_000, MAY_10, false)));

        assertEquals(10_000_000, report.income);
        assertEquals("Hidden transactions still count in totals", 450_000, report.expense);
        assertEquals(30, report.dailyExpense.length);
        assertEquals(100_000, report.dailyExpense[0]);
        assertEquals(350_000, report.dailyExpense[14]);
        assertArrayEquals("Days 1-7, 8-14, 15-21, 22-28, 29-30", new long[]{100_000, 0, 350_000, 0, 0},
                report.weeklyExpense);

        assertEquals("Đi lại", report.expenseByCategory.get(0).name);
        assertEquals(300_000, report.expenseByCategory.get(0).total);
        assertEquals(150_000, report.expenseByCategory.get(1).total);

        assertEquals(YearMonth.of(2026, 6), report.comparedMonths[0]);
        assertEquals(NOVEMBER, report.comparedMonths[5]);
        assertArrayEquals("May is outside the six months", new long[]{0, 0, 0, 0, 70_000, 450_000},
                report.comparedExpense);
        assertEquals(10_000_000, report.comparedIncome[5]);

        assertEquals("The shared file leaves hidden ones out", 3, report.exported.size());
        assertEquals(1, report.hiddenCount);
        assertFalse(report.isEmpty());

        // October spent 70.000 on food only: travel grew by 300.000, food by 80.000.
        assertEquals("Đi lại", report.risingCategory);
        assertEquals(300_000, report.risingAmount);
        assertEquals(Integer.valueOf(543), report.expenseChangePercent()); // 450 vs 70
        assertEquals(Integer.valueOf(95), report.savingsPercent());
    }

    @Test
    public void spendingLessThanLastMonthWithoutIncomeGivesNoRisingCategoryOrSavings() {
        MonthReport report = new MonthReport(NOVEMBER, Arrays.asList(
                row(TransactionType.EXPENSE, "Ăn uống", 200_000, OCT_31_LATE, false),
                row(TransactionType.EXPENSE, "Ăn uống", 50_000, NOV_15, false)));
        assertEquals(null, report.risingCategory);
        assertEquals(Integer.valueOf(-75), report.expenseChangePercent());
        assertEquals(null, report.savingsPercent());
        assertEquals("No previous month to compare with", null,
                new MonthReport(NOVEMBER, Collections.singletonList(
                        row(TransactionType.EXPENSE, "Ăn uống", 50_000, NOV_15, false))).expenseChangePercent());
    }

    @Test
    public void monthWithoutTransactionsIsEmpty() {
        assertTrue(new MonthReport(NOVEMBER, Collections.emptyList()).isEmpty());
    }

    @Test
    public void tableKeepsAmountsAsNumbersAndNotesAsText() {
        ReportRow lunch = row(TransactionType.EXPENSE, "Ăn uống", 120_000, NOV_15, false);
        lunch.note = "Bún, chả";
        ReportRow salary = row(TransactionType.INCOME, "Lương", 5_000_000, NOV_15, false);
        List<List<Object>> table = new MonthReport(NOVEMBER, Arrays.asList(lunch, salary))
                .toTable("Ngày,Loại,Danh mục,Số tiền,Ghi chú", "Thu", "Chi");

        assertEquals(Arrays.asList("Ngày", "Loại", "Danh mục", "Số tiền", "Ghi chú"), table.get(0));
        assertEquals(Arrays.asList("15/11/2026", "Chi", "Ăn uống", 120_000L, "Bún, chả"), table.get(1));
        assertEquals(Arrays.asList("15/11/2026", "Thu", "Lương", 5_000_000L, ""), table.get(2));
    }

    @Test
    public void tableOfEveryTransactionKeepsAllMonths() {
        List<List<Object>> table = MonthReport.toTable(Arrays.asList(
                row(TransactionType.EXPENSE, "Ăn uống", 999_000, MAY_10, false),
                row(TransactionType.INCOME, "Lương", 10_000_000, NOV_15, false)), "Ngày,Loại", "Thu", "Chi");
        assertEquals(3, table.size());
        assertEquals("10/05/2026", table.get(1).get(0));
        assertEquals("15/11/2026", table.get(2).get(0));
    }

    @Test
    public void incomeIsSplitIntoNeedsWantsAndSavings() {
        ReportRow food = row(TransactionType.EXPENSE, "Ăn uống", 6_000_000, NOV_15, false);
        food.categoryId = "sys_food";
        ReportRow bills = row(TransactionType.EXPENSE, "Hóa đơn", 1_000_000, NOV_15, true);
        bills.categoryId = "sys_bills";
        ReportRow games = row(TransactionType.EXPENSE, "Game", 2_000_000, NOV_15, false);
        games.categoryId = "custom-uuid";
        ReportRow salary = row(TransactionType.INCOME, "Lương", 10_000_000, NOV_15, false);
        salary.categoryId = "sys_salary";
        ReportRow octoberFood = row(TransactionType.EXPENSE, "Ăn uống", 9_000_000, OCT_31_LATE, false);
        octoberFood.categoryId = "sys_food";
        IncomePlan plan = new MonthReport(NOVEMBER, Arrays.asList(food, bills, games, salary, octoberFood))
                .plan(IncomePlan.RULE_50_30_20);

        assertEquals(5_000_000, plan.target(IncomePlan.NEEDS));
        assertEquals(3_000_000, plan.target(IncomePlan.WANTS));
        assertEquals(2_000_000, plan.target(IncomePlan.SAVINGS));
        assertEquals("Hidden bills count too; October does not", 7_000_000, plan.actual(IncomePlan.NEEDS));
        assertEquals("Custom categories are wants", 2_000_000, plan.actual(IncomePlan.WANTS));
        assertEquals(1_000_000, plan.actual(IncomePlan.SAVINGS));
        assertEquals(2_000_000, plan.overBy(IncomePlan.NEEDS));
        assertEquals(0, plan.overBy(IncomePlan.WANTS));
        assertEquals("Saved 1.000.000 of the 2.000.000 aimed for", 1_000_000, plan.overBy(IncomePlan.SAVINGS));

        IncomePlan own = new MonthReport(NOVEMBER, Arrays.asList(food, salary)).plan(new int[]{70, 20, 10});
        assertEquals(7_000_000, own.target(IncomePlan.NEEDS));
        assertEquals(0, own.overBy(IncomePlan.NEEDS));
        assertEquals(4_000_000, own.actual(IncomePlan.SAVINGS));
    }

    @Test
    public void onlySharesAddingUpToHundredAreAccepted() {
        assertTrue(IncomePlan.isValid(new int[]{50, 30, 20}));
        assertTrue(IncomePlan.isValid(new int[]{100, 0, 0}));
        assertFalse(IncomePlan.isValid(new int[]{50, 30, 30}));
        assertFalse(IncomePlan.isValid(new int[]{120, -10, -10}));
        assertFalse(IncomePlan.isValid(new int[]{50, 50}));
        assertFalse(IncomePlan.isValid(null));
    }

    private static ReportRow row(String type, String category, long amount, long date, boolean hidden) {
        ReportRow row = new ReportRow();
        row.type = type;
        row.categoryName = category;
        row.categoryColor = "#94A3B8";
        row.amountVnd = amount;
        row.date = date;
        row.isHidden = hidden;
        return row;
    }
}

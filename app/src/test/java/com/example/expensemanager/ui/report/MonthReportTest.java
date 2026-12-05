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
    public void csvQuotesSpecialCharactersAndDisarmsFormulas() {
        ReportRow lunch = row(TransactionType.EXPENSE, "Ăn uống", 120_000, NOV_15, false);
        lunch.note = "Bún, chả \"ngon\"";
        ReportRow formula = row(TransactionType.INCOME, "Lương", 5_000_000, NOV_15, false);
        formula.note = "=HYPERLINK(\"x\")";
        String csv = new MonthReport(NOVEMBER, Arrays.asList(lunch, formula)).toCsv("Ngày,Loại", "Thu", "Chi");

        String[] lines = csv.split("\r\n");
        assertEquals(MonthReport.BOM + "Ngày,Loại", lines[0]);
        assertEquals("15/11/2026,Chi,Ăn uống,120000,\"Bún, chả \"\"ngon\"\"\"", lines[1]);
        assertEquals("15/11/2026,Thu,Lương,5000000,\"'=HYPERLINK(\"\"x\"\")\"", lines[2]);
    }

    @Test
    public void csvOfEveryTransactionKeepsAllMonths() {
        String csv = MonthReport.toCsv(Arrays.asList(
                row(TransactionType.EXPENSE, "Ăn uống", 999_000, MAY_10, false),
                row(TransactionType.INCOME, "Lương", 10_000_000, NOV_15, false)), "Ngày,Loại", "Thu", "Chi");
        String[] lines = csv.split("\r\n");
        assertEquals(3, lines.length);
        assertTrue(lines[1].startsWith("10/05/2026,Chi,"));
        assertTrue(lines[2].startsWith("15/11/2026,Thu,"));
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

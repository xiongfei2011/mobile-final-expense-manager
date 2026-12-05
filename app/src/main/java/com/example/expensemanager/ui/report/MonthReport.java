package com.example.expensemanager.ui.report;

import androidx.annotation.Nullable;

import com.example.expensemanager.data.model.ReportRow;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.data.repository.ReportRepository;
import com.example.expensemanager.util.DateRanges;

import java.time.Instant;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Everything the Report tab shows and exports for one month. Plain Java, so it is unit tested. */
public final class MonthReport {
    public final YearMonth month;
    public final long income;
    public final long expense;
    /** Index 0 is day 1 of the month. */
    public final long[] dailyExpense;
    /** Index 0 is days 1-7, index 1 days 8-14, ...; the last week holds what is left of the month. */
    public final long[] weeklyExpense;
    /** Largest first. */
    public final List<CategoryTotal> expenseByCategory;
    /** Oldest first, ending with {@link #month}. */
    public final YearMonth[] comparedMonths = new YearMonth[ReportRepository.COMPARED_MONTHS];
    public final long[] comparedIncome = new long[ReportRepository.COMPARED_MONTHS];
    public final long[] comparedExpense = new long[ReportRepository.COMPARED_MONTHS];
    /** The month's transactions for the CSV/PDF; hidden ones are left out because the file is shared. */
    public final List<ReportRow> exported = new ArrayList<>();
    /** How many of the month's transactions {@link #exported} leaves out. */
    public final int hiddenCount;
    /** The category whose spending grew the most since the previous month; null when none grew. */
    @Nullable
    public final String risingCategory;
    public final long risingAmount;
    /** This month's spending on needs and on wants, for {@link #plan}. */
    private final long needsExpense;
    private final long wantsExpense;

    public static final class CategoryTotal {
        public final String name;
        public final String color;
        public final long total;

        CategoryTotal(String name, String color, long total) {
            this.name = name;
            this.color = color;
            this.total = total;
        }
    }

    public MonthReport(YearMonth month, List<ReportRow> rows) {
        this.month = month;
        dailyExpense = new long[month.lengthOfMonth()];
        weeklyExpense = new long[(month.lengthOfMonth() + 6) / 7];
        for (int i = 0; i < comparedMonths.length; i++) {
            comparedMonths[i] = month.minusMonths(comparedMonths.length - 1 - i);
        }
        long monthIncome = 0;
        long monthExpense = 0;
        int hidden = 0;
        long needs = 0;
        long wants = 0;
        Map<String, CategoryTotal> byCategory = new LinkedHashMap<>();
        Map<String, Long> previousByCategory = new HashMap<>();
        YearMonth previousMonth = month.minusMonths(1);
        for (ReportRow row : rows) {
            YearMonth rowMonth = DateRanges.monthOf(row.date);
            boolean isExpense = TransactionType.EXPENSE.equals(row.type);
            int compared = comparedMonths.length - 1 - (int) rowMonth.until(month, ChronoUnit.MONTHS);
            if (compared >= 0 && compared < comparedMonths.length) {
                if (isExpense) {
                    comparedExpense[compared] += row.amountVnd;
                } else {
                    comparedIncome[compared] += row.amountVnd;
                }
            }
            if (isExpense && rowMonth.equals(previousMonth)) {
                previousByCategory.merge(row.categoryName, row.amountVnd, Long::sum);
            }
            if (!rowMonth.equals(month)) {
                continue;
            }
            if (row.isHidden) {
                hidden++;
            } else {
                exported.add(row);
            }
            if (!isExpense) {
                monthIncome += row.amountVnd;
                continue;
            }
            monthExpense += row.amountVnd;
            if (IncomePlan.isNeed(row.categoryId)) {
                needs += row.amountVnd;
            } else {
                wants += row.amountVnd;
            }
            int day = Instant.ofEpochMilli(row.date).atZone(DateRanges.ZONE).getDayOfMonth();
            dailyExpense[day - 1] += row.amountVnd;
            weeklyExpense[(day - 1) / 7] += row.amountVnd;
            CategoryTotal old = byCategory.get(row.categoryName);
            byCategory.put(row.categoryName, new CategoryTotal(row.categoryName, row.categoryColor,
                    (old == null ? 0 : old.total) + row.amountVnd));
        }
        income = monthIncome;
        expense = monthExpense;
        hiddenCount = hidden;
        needsExpense = needs;
        wantsExpense = wants;
        List<CategoryTotal> sorted = new ArrayList<>(byCategory.values());
        sorted.sort((a, b) -> Long.compare(b.total, a.total));
        expenseByCategory = Collections.unmodifiableList(sorted);

        String rising = null;
        long risingBy = 0;
        for (CategoryTotal category : sorted) {
            long grew = category.total - previousByCategory.getOrDefault(category.name, 0L);
            if (grew > risingBy) {
                rising = category.name;
                risingBy = grew;
            }
        }
        risingCategory = rising;
        risingAmount = risingBy;
    }

    /** Rounded change of spending against the previous month; null when that month had none. */
    @Nullable
    public Integer expenseChangePercent() {
        long previous = comparedExpense[comparedExpense.length - 2];
        return previous == 0 ? null : (int) Math.round((expense - previous) * 100.0 / previous);
    }

    /** Share of income left after spending (negative when spending was higher); null without income. */
    @Nullable
    public Integer savingsPercent() {
        return income == 0 ? null : (int) ((income - expense) * 100 / income);
    }

    /** The month's income split by {@code percents} (needs, wants, savings), next to what really happened. */
    public IncomePlan plan(int[] percents) {
        return new IncomePlan(percents, income, needsExpense, wantsExpense);
    }

    public boolean isEmpty() {
        return income == 0 && expense == 0;
    }

    /**
     * The month as CSV that Excel opens with Vietnamese intact (UTF-8 with BOM).
     * The labels come from string resources so the file follows the app language.
     */
    public String toCsv(String header, String incomeWord, String expenseWord) {
        return toCsv(exported, header, incomeWord, expenseWord);
    }

    /** Any list of rows in the same CSV layout, for the export of every transaction. */
    static String toCsv(List<ReportRow> rows, String header, String incomeWord, String expenseWord) {
        StringBuilder csv = new StringBuilder().append(BOM).append(header).append("\r\n");
        for (ReportRow row : rows) {
            csv.append(DateRanges.DAY.format(Instant.ofEpochMilli(row.date))).append(',')
                    .append(TransactionType.EXPENSE.equals(row.type) ? expenseWord : incomeWord).append(',')
                    .append(csvField(row.categoryName)).append(',')
                    .append(row.amountVnd).append(',')
                    .append(csvField(row.note == null ? "" : row.note)).append("\r\n");
        }
        return csv.toString();
    }

    /** Excel only reads the file as UTF-8 when it starts with this mark. */
    static final char BOM = (char) 0xFEFF;

    static String csvField(String text) {
        // A note starting with = + - @ would run as a formula when the file is opened in Excel.
        String safe = !text.isEmpty() && "=+-@".indexOf(text.charAt(0)) >= 0 ? "'" + text : text;
        if (safe.contains(",") || safe.contains("\"") || safe.contains("\n") || safe.contains("\r")) {
            return '"' + safe.replace("\"", "\"\"") + '"';
        }
        return safe;
    }
}

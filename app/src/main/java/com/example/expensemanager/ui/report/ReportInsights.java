package com.example.expensemanager.ui.report;

import android.content.Context;

import com.example.expensemanager.R;
import com.example.expensemanager.util.CurrencyFormatter;

import java.util.ArrayList;
import java.util.List;

/** Plain-language feedback on a month, shown on the Report tab and in the PDF. */
final class ReportInsights {
    /** The share of income commonly advised to keep (the "20" of the 50/30/20 rule). */
    private static final int ADVISED_SAVINGS_PERCENT = 20;
    /** Changes this small are reported as "about the same". */
    private static final int SAME_PERCENT = 5;

    private ReportInsights() {
    }

    static List<String> describe(Context context, MonthReport report) {
        List<String> lines = new ArrayList<>();
        Integer change = report.expenseChangePercent();
        if (change != null) {
            if (change > SAME_PERCENT) {
                lines.add(context.getString(R.string.report_insight_more, change));
            } else if (change < -SAME_PERCENT) {
                lines.add(context.getString(R.string.report_insight_less, -change));
            } else {
                lines.add(context.getString(R.string.report_insight_same));
            }
        }
        if (report.risingCategory != null) {
            lines.add(context.getString(R.string.report_insight_rising,
                    report.risingCategory, CurrencyFormatter.formatVND(report.risingAmount)));
        }
        Integer savings = report.savingsPercent();
        if (savings == null) {
            if (report.expense > 0) {
                lines.add(context.getString(R.string.report_insight_no_income));
            }
        } else if (report.expense > report.income) {
            lines.add(context.getString(R.string.report_insight_overspent,
                    CurrencyFormatter.formatVND(report.expense - report.income)));
        } else if (savings >= ADVISED_SAVINGS_PERCENT || report.expenseByCategory.isEmpty()) {
            lines.add(context.getString(R.string.report_insight_saving_good, savings));
        } else {
            lines.add(context.getString(R.string.report_insight_saving_low, savings,
                    report.expenseByCategory.get(0).name));
        }
        return lines;
    }
}

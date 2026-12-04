package com.example.expensemanager.ui.chat;

import androidx.annotation.Nullable;

import com.example.expensemanager.data.model.BudgetProgress;
import com.example.expensemanager.data.model.DebtEntity;
import com.example.expensemanager.data.model.DebtProgress;
import com.example.expensemanager.ui.report.MonthReport;
import com.example.expensemanager.ui.transaction.CategorySuggester;
import com.example.expensemanager.util.CurrencyFormatter;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Answers money questions from the data on this phone by matching keywords; no AI service, so it
 * works offline and needs no API key. Questions and answers are Vietnamese, accents optional.
 */
public final class ChatBot {
    private static final Pattern MONTH = Pattern.compile(" thang (\\d{1,2})(?: nam)?(?: (\\d{4}))? ");
    static final String HELP = "Bạn có thể hỏi mình:\n"
            + "• Tháng này chi bao nhiêu?\n"
            + "• Tháng trước chi cho ăn uống bao nhiêu?\n"
            + "• Danh mục nào tốn nhất?\n"
            + "• So với tháng trước thế nào?\n"
            + "• Ngân sách còn bao nhiêu?\n"
            + "• Mình đang nợ ai?\n"
            + "• Có lời khuyên gì không?";

    private ChatBot() {
    }

    /** What an answer is built from: everything for the asked month, read before answering. */
    public static final class Data {
        final MonthReport report;
        final List<BudgetProgress> budgets;
        final List<DebtProgress> debts;
        final List<String> insights;

        public Data(MonthReport report, List<BudgetProgress> budgets, List<DebtProgress> debts,
                    List<String> insights) {
            this.report = report;
            this.budgets = budgets;
            this.debts = debts;
            this.insights = insights;
        }
    }

    /** The month a question is about: "tháng trước", "tháng 11", "tháng 11/2025", else this month. */
    public static YearMonth monthOf(String question, YearMonth current) {
        String text = pad(question);
        if (has(text, "thang truoc")) {
            return current.minusMonths(1);
        }
        Matcher match = MONTH.matcher(text);
        if (match.find()) {
            int month = Integer.parseInt(match.group(1));
            if (month >= 1 && month <= 12) {
                if (match.group(2) != null) {
                    return YearMonth.of(Integer.parseInt(match.group(2)), month);
                }
                YearMonth sameYear = YearMonth.of(current.getYear(), month);
                return sameYear.isAfter(current) ? sameYear.minusYears(1) : sameYear; // "tháng 12" in May is last year's
            }
        }
        return current;
    }

    public static String answer(String question, YearMonth current, LocalDate today, Data data) {
        String text = pad(question);
        MonthReport report = data.report;
        String when = report.month.equals(current) ? "Tháng này"
                : report.month.equals(current.minusMonths(1)) ? "Tháng trước"
                : "Tháng " + report.month.getMonthValue() + "/" + report.month.getYear();

        if (has(text, "xin chao", "chao", "hello", "hi", "giup", "huong dan", "lam duoc gi", "hoi gi")) {
            return HELP;
        }
        if (has(text, "no", "vay", "cho vay", "ai no")) {
            return debts(data.debts, today);
        }
        if (has(text, "ngan sach", "han muc")) {
            return budgets(data.budgets, text, when);
        }
        if (has(text, "loi khuyen", "khuyen", "goi y", "nen lam gi", "lam sao", "the nao de")) {
            return data.insights.isEmpty() ? when + " chưa có giao dịch nào để nhận xét."
                    : "Nhận xét " + lower(when) + ":\n• " + String.join("\n• ", data.insights);
        }
        if (has(text, "so voi", "so sanh", "tang", "giam")) {
            return compare(report, when);
        }
        if (has(text, "nhieu nhat", "ton nhat", "lon nhat", "top")) {
            return topCategories(report, when);
        }
        // Before income: "tiết kiệm được" and "kiếm được" are the same words without accents.
        if (has(text, "so du", "con du", "du bao nhieu", "tiet kiem")) {
            return balance(report, when);
        }
        if (has(text, "thu nhap", "thu bao nhieu", "thu duoc", "kiem duoc")) {
            return when + " bạn thu " + money(report.income) + ".";
        }
        if (has(text, "chi", "tieu", "xai", "ton", "het bao nhieu")) {
            return spending(report, text, when);
        }
        return "Mình chưa hiểu câu này. " + HELP;
    }

    private static String spending(MonthReport report, String text, String when) {
        MonthReport.CategoryTotal category = mentionedCategory(report, text);
        if (category != null) {
            return when + " bạn chi cho " + category.name + " " + money(category.total) + " ("
                    + Math.round(100.0 * category.total / report.expense) + "% tổng chi).";
        }
        if (report.expense == 0) {
            return when + " bạn chưa chi khoản nào.";
        }
        return when + " bạn đã chi " + money(report.expense) + ", thu " + money(report.income)
                + ", còn dư " + money(report.income - report.expense) + ".";
    }

    private static String balance(MonthReport report, String when) {
        String line = when + " thu " + money(report.income) + ", chi " + money(report.expense)
                + ", còn dư " + money(report.income - report.expense) + ".";
        Integer savings = report.savingsPercent();
        return savings == null ? line : line + " Bạn giữ lại được " + savings + "% thu nhập.";
    }

    private static String topCategories(MonthReport report, String when) {
        if (report.expenseByCategory.isEmpty()) {
            return when + " bạn chưa chi khoản nào.";
        }
        StringBuilder out = new StringBuilder(when + " tốn nhiều nhất:");
        List<MonthReport.CategoryTotal> top = report.expenseByCategory.subList(
                0, Math.min(3, report.expenseByCategory.size()));
        for (int i = 0; i < top.size(); i++) {
            MonthReport.CategoryTotal category = top.get(i);
            out.append('\n').append(i + 1).append(". ").append(category.name).append(": ")
                    .append(money(category.total)).append(" (")
                    .append(Math.round(100.0 * category.total / report.expense)).append("%)");
        }
        return out.toString();
    }

    private static String compare(MonthReport report, String when) {
        Integer change = report.expenseChangePercent();
        if (change == null) {
            return "Tháng trước đó không có khoản chi nào để so sánh.";
        }
        String line = when + " bạn chi " + money(report.expense)
                + (change == 0 ? ", bằng tháng trước."
                : change > 0 ? ", nhiều hơn tháng trước " + change + "%."
                : ", ít hơn tháng trước " + (-change) + "%.");
        if (report.risingCategory != null) {
            line += " Tăng nhiều nhất là " + report.risingCategory + " (thêm " + money(report.risingAmount) + ").";
        }
        return line;
    }

    private static String budgets(List<BudgetProgress> budgets, String text, String when) {
        if (budgets.isEmpty()) {
            return when + " bạn chưa đặt ngân sách nào. Vào tab Ngân sách để đặt hạn mức.";
        }
        List<BudgetProgress> asked = new ArrayList<>();
        for (BudgetProgress budget : budgets) {
            if (budget.categoryName != null && has(text, CategorySuggester.normalize(budget.categoryName))) {
                asked.add(budget);
            }
        }
        StringBuilder out = new StringBuilder("Ngân sách " + lower(when) + ":");
        for (BudgetProgress budget : asked.isEmpty() ? budgets : asked) {
            String name = budget.categoryName != null ? budget.categoryName : "Tổng chi tháng";
            out.append("\n• ").append(name).append(": đã dùng ").append(budget.percent()).append("%, ")
                    .append(budget.remaining() >= 0 ? "còn " + money(budget.remaining())
                            : "vượt " + money(-budget.remaining()));
        }
        return out.toString();
    }

    private static String debts(List<DebtProgress> debts, LocalDate today) {
        long owe = 0;
        long owed = 0;
        List<String> lines = new ArrayList<>();
        for (DebtProgress debt : debts) {
            if (debt.isDone()) {
                continue;
            }
            boolean borrowed = DebtEntity.BORROW.equals(debt.debt.type);
            if (borrowed) {
                owe += debt.remaining();
            } else {
                owed += debt.remaining();
            }
            lines.add("• " + (borrowed ? "Nợ " : "Được ") + debt.debt.personName + (borrowed ? " " : " trả ")
                    + money(debt.remaining()) + (debt.isOverdue(today) ? " (quá hạn)" : ""));
        }
        if (lines.isEmpty()) {
            return "Bạn không còn khoản vay hay cho vay nào chưa trả xong.";
        }
        return "Còn phải trả " + money(owe) + ", còn phải thu " + money(owed) + ":\n" + String.join("\n", lines);
    }

    @Nullable
    private static MonthReport.CategoryTotal mentionedCategory(MonthReport report, String text) {
        for (MonthReport.CategoryTotal category : report.expenseByCategory) {
            if (has(text, CategorySuggester.normalize(category.name))) {
                return category;
            }
        }
        return null;
    }

    /** Accent-free, lower case, single spaces, padded so whole words match as " word ". */
    private static String pad(String text) {
        return " " + CategorySuggester.normalize(text) + " ";
    }

    private static boolean has(String padded, String... phrases) {
        for (String phrase : phrases) {
            if (!phrase.isEmpty() && padded.contains(" " + phrase + " ")) {
                return true;
            }
        }
        return false;
    }

    private static String lower(String when) {
        return Character.toLowerCase(when.charAt(0)) + when.substring(1);
    }

    private static String money(long amount) {
        return CurrencyFormatter.formatVND(amount);
    }
}

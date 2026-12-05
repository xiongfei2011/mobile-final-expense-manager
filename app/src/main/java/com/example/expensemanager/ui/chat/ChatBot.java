package com.example.expensemanager.ui.chat;

import android.content.Context;

import androidx.annotation.Nullable;

import com.example.expensemanager.R;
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
 * works offline and needs no API key. It reads and answers in the app's language (Vietnamese or
 * English); accents are optional.
 */
public final class ChatBot {

    /** The keywords of one language, accent-free and lower case, matched as whole words. */
    private static final class Words {
        final String[] help, debts, budgets, advice, compare, top, balance, income, spending;
        final String[] lastMonth;
        /** "so với tháng trước" asks about this month compared with the last, not about the last one. */
        final String[] comparedWithLast;
        /** Group 1 is the month (a number or an English name), group 2 an optional year. */
        final Pattern month;

        Words(String[] help, String[] debts, String[] budgets, String[] advice, String[] compare,
              String[] top, String[] balance, String[] income, String[] spending, String[] lastMonth,
              String[] comparedWithLast, Pattern month) {
            this.help = help;
            this.debts = debts;
            this.budgets = budgets;
            this.advice = advice;
            this.compare = compare;
            this.top = top;
            this.balance = balance;
            this.income = income;
            this.spending = spending;
            this.lastMonth = lastMonth;
            this.comparedWithLast = comparedWithLast;
            this.month = month;
        }
    }

    private static final Words VI = new Words(
            new String[]{"xin chao", "chao", "hello", "hi", "giup", "huong dan", "lam duoc gi", "hoi gi"},
            new String[]{"no", "vay", "cho vay", "ai no"},
            new String[]{"ngan sach", "han muc"},
            new String[]{"loi khuyen", "khuyen", "goi y", "nen lam gi", "lam sao", "the nao de"},
            new String[]{"so voi", "so sanh", "tang", "giam"},
            new String[]{"nhieu nhat", "ton nhat", "lon nhat", "top"},
            // Before income: "tiết kiệm được" and "kiếm được" are the same words without accents.
            new String[]{"so du", "con du", "du bao nhieu", "tiet kiem"},
            new String[]{"thu nhap", "thu bao nhieu", "thu duoc", "kiem duoc"},
            new String[]{"chi", "tieu", "xai", "ton", "het bao nhieu"},
            new String[]{"thang truoc"},
            new String[]{"so voi thang truoc", "so thang truoc", "hon thang truoc"},
            Pattern.compile(" thang (\\d{1,2})(?: nam)?(?: (\\d{4}))? "));

    private static final String[] MONTH_NAMES = {"january", "february", "march", "april", "may", "june",
            "july", "august", "september", "october", "november", "december"};

    private static final Words EN = new Words(
            new String[]{"hello", "hi", "hey", "help", "what can you do", "how to use"},
            new String[]{"owe", "debt", "debts", "loan", "loans", "lend", "lent", "borrow", "borrowed"},
            new String[]{"budget", "budgets", "limit", "limits"},
            new String[]{"advice", "tip", "tips", "suggest", "suggestion", "recommend", "what should i do"},
            new String[]{"compare", "compared", "vs", "versus", "increase", "decrease", "more than", "less than"},
            new String[]{"most", "biggest", "top", "largest", "highest"},
            new String[]{"balance", "left over", "save", "saved", "saving", "savings"},
            new String[]{"income", "earn", "earned", "earning", "earnings"},
            new String[]{"spend", "spent", "spending", "expense", "expenses", "cost", "costs"},
            new String[]{"last month", "previous month"},
            new String[]{"than last month", "with last month", "to last month", "vs last month",
                    "than the previous month", "with the previous month"},
            Pattern.compile(" (" + String.join("|", MONTH_NAMES) + ")(?: (\\d{4}))? "));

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

    /** What the bot can answer, shown when it starts and when it does not understand. */
    public static String help(Context context) {
        return context.getString(R.string.chat_help);
    }

    /** The month a question is about: "tháng trước", "tháng 11/2025", "last month", "November", else this month. */
    public static YearMonth monthOf(Context context, String question, YearMonth current) {
        Words words = words(context);
        String text = pad(question);
        if (has(text, words.lastMonth) && !has(text, words.comparedWithLast)) {
            return current.minusMonths(1);
        }
        Matcher match = words.month.matcher(text);
        if (match.find()) {
            int named = indexOf(MONTH_NAMES, match.group(1));
            int month = named >= 0 ? named + 1 : Integer.parseInt(match.group(1));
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

    public static String answer(Context context, String question, YearMonth current, LocalDate today, Data data) {
        Words words = words(context);
        String text = pad(question);
        MonthReport report = data.report;
        String when = report.month.equals(current) ? context.getString(R.string.chat_when_this)
                : report.month.equals(current.minusMonths(1)) ? context.getString(R.string.chat_when_last)
                : context.getString(R.string.chat_when_month, report.month.getMonthValue(), report.month.getYear());

        if (has(text, words.help)) {
            return help(context);
        }
        if (has(text, words.debts)) {
            return debts(context, data.debts, today);
        }
        if (has(text, words.budgets)) {
            return budgets(context, data.budgets, text, when);
        }
        if (has(text, words.advice)) {
            return data.insights.isEmpty() ? context.getString(R.string.chat_no_insights, when)
                    : context.getString(R.string.chat_insights, lower(when)) + "\n• " + String.join("\n• ", data.insights);
        }
        if (has(text, words.compare)) {
            return compare(context, report, when);
        }
        if (has(text, words.top)) {
            return topCategories(context, report, when);
        }
        if (has(text, words.balance)) {
            return balance(context, report, when);
        }
        if (has(text, words.income)) {
            return context.getString(R.string.chat_income, when, money(report.income));
        }
        if (has(text, words.spending)) {
            return spending(context, report, text, when);
        }
        return context.getString(R.string.chat_not_understood, help(context));
    }

    private static String spending(Context context, MonthReport report, String text, String when) {
        MonthReport.CategoryTotal category = mentionedCategory(report, text);
        if (category != null) {
            return context.getString(R.string.chat_spent_category, when, category.name, money(category.total),
                    Math.round(100.0 * category.total / report.expense));
        }
        if (report.expense == 0) {
            return context.getString(R.string.chat_no_spending, when);
        }
        return context.getString(R.string.chat_spent, when, money(report.expense), money(report.income),
                money(report.income - report.expense));
    }

    private static String balance(Context context, MonthReport report, String when) {
        String line = context.getString(R.string.chat_balance, when, money(report.income), money(report.expense),
                money(report.income - report.expense));
        Integer savings = report.savingsPercent();
        return savings == null ? line : line + " " + context.getString(R.string.chat_savings, savings);
    }

    private static String topCategories(Context context, MonthReport report, String when) {
        if (report.expenseByCategory.isEmpty()) {
            return context.getString(R.string.chat_no_spending, when);
        }
        StringBuilder out = new StringBuilder(context.getString(R.string.chat_top_header, when));
        List<MonthReport.CategoryTotal> top = report.expenseByCategory.subList(
                0, Math.min(3, report.expenseByCategory.size()));
        for (int i = 0; i < top.size(); i++) {
            MonthReport.CategoryTotal category = top.get(i);
            out.append('\n').append(context.getString(R.string.chat_top_line, i + 1, category.name,
                    money(category.total), Math.round(100.0 * category.total / report.expense)));
        }
        return out.toString();
    }

    private static String compare(Context context, MonthReport report, String when) {
        Integer change = report.expenseChangePercent();
        if (change == null) {
            return context.getString(R.string.chat_compare_none);
        }
        String line = change == 0 ? context.getString(R.string.chat_compare_same, when, money(report.expense))
                : change > 0 ? context.getString(R.string.chat_compare_more, when, money(report.expense), change)
                : context.getString(R.string.chat_compare_less, when, money(report.expense), -change);
        if (report.risingCategory != null) {
            line += " " + context.getString(R.string.chat_compare_rising, report.risingCategory, money(report.risingAmount));
        }
        return line;
    }

    private static String budgets(Context context, List<BudgetProgress> budgets, String text, String when) {
        if (budgets.isEmpty()) {
            return context.getString(R.string.chat_no_budgets, when);
        }
        List<BudgetProgress> asked = new ArrayList<>();
        for (BudgetProgress budget : budgets) {
            if (budget.categoryName != null && has(text, CategorySuggester.normalize(budget.categoryName))) {
                asked.add(budget);
            }
        }
        StringBuilder out = new StringBuilder(context.getString(R.string.chat_budgets_header, lower(when)));
        for (BudgetProgress budget : asked.isEmpty() ? budgets : asked) {
            String name = budget.categoryName != null ? budget.categoryName
                    : context.getString(R.string.budget_whole_month);
            out.append('\n').append(budget.remaining() >= 0
                    ? context.getString(R.string.chat_budget_left, name, budget.percent(), money(budget.remaining()))
                    : context.getString(R.string.chat_budget_over, name, budget.percent(), money(-budget.remaining())));
        }
        return out.toString();
    }

    private static String debts(Context context, List<DebtProgress> debts, LocalDate today) {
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
            String line = context.getString(borrowed ? R.string.chat_debt_owe : R.string.chat_debt_owed,
                    debt.debt.personName, money(debt.remaining()));
            lines.add(debt.isOverdue(today) ? line + " " + context.getString(R.string.chat_overdue) : line);
        }
        if (lines.isEmpty()) {
            return context.getString(R.string.chat_no_debts);
        }
        return context.getString(R.string.chat_debts_header, money(owe), money(owed)) + "\n" + String.join("\n", lines);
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

    /** One language's words only: "nợ" without accents is the English "no". */
    private static Words words(Context context) {
        return "en".equals(context.getResources().getConfiguration().getLocales().get(0).getLanguage()) ? EN : VI;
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

    private static int indexOf(String[] names, String name) {
        for (int i = 0; i < names.length; i++) {
            if (names[i].equals(name)) {
                return i;
            }
        }
        return -1;
    }

    private static String lower(String when) {
        return Character.toLowerCase(when.charAt(0)) + when.substring(1);
    }

    private static String money(long amount) {
        return CurrencyFormatter.formatVND(amount);
    }
}

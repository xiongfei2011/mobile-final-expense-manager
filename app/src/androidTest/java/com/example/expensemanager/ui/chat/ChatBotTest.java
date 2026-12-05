package com.example.expensemanager.ui.chat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.res.Configuration;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.expensemanager.data.model.BudgetEntity;
import com.example.expensemanager.data.model.BudgetProgress;
import com.example.expensemanager.data.model.DebtEntity;
import com.example.expensemanager.data.model.DebtProgress;
import com.example.expensemanager.data.model.ReportRow;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.ui.report.MonthReport;
import com.example.expensemanager.util.DateRanges;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** On the phone because the answers come from strings.xml; each language is forced, whatever the app shows. */
@RunWith(AndroidJUnit4.class)
public class ChatBotTest {
    private static final YearMonth DEC = YearMonth.of(2026, 12);
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 4);
    private static final Context VI = in("vi");
    private static final Context EN = in("en");

    @Test
    public void theMonthComesFromTheQuestion() {
        assertEquals(DEC, ChatBot.monthOf(VI, "Tháng này chi bao nhiêu?", DEC));
        assertEquals(YearMonth.of(2026, 11), ChatBot.monthOf(VI, "tháng trước tiêu nhiều không", DEC));
        assertEquals(YearMonth.of(2026, 10), ChatBot.monthOf(VI, "Tháng 10 chi bao nhiêu", DEC));
        assertEquals(YearMonth.of(2025, 3), ChatBot.monthOf(VI, "tháng 3/2025 thì sao", DEC));
        assertEquals("A later month without a year is last year's",
                YearMonth.of(2025, 12), ChatBot.monthOf(VI, "tháng 12", YearMonth.of(2026, 5)));
        assertEquals("Comparing with last month asks about this month",
                DEC, ChatBot.monthOf(VI, "So với tháng trước thế nào?", DEC));
    }

    @Test
    public void spendingIncomeAndOneCategory() {
        ChatBot.Data data = data("Lương", "Ăn uống", "Đi lại");
        assertAnswer(VI, "Tháng này chi bao nhiêu?", data, "Tháng này bạn đã chi 1.000.000", "thu 10.000.000");
        assertAnswer(VI, "chi cho an uong bao nhieu", data, "Ăn uống 600.000", "60%");
        assertAnswer(VI, "Thu nhập tháng này?", data, "thu 10.000.000");
        assertAnswer(VI, "Tiết kiệm được bao nhiêu", data, "còn dư 9.000.000", "90% thu nhập");
    }

    @Test
    public void topCategoriesAndComparison() {
        ChatBot.Data data = data("Lương", "Ăn uống", "Đi lại");
        assertAnswer(VI, "Danh mục nào tốn nhất?", data, "1. Ăn uống", "2. Đi lại");
        assertAnswer(VI, "So với tháng trước thế nào?", data, "nhiều hơn tháng trước 100%", "Ăn uống");
    }

    @Test
    public void budgetsDebtsAndHelp() {
        ChatBot.Data data = data("Lương", "Ăn uống", "Đi lại");
        assertAnswer(VI, "Ngân sách ăn uống còn bao nhiêu?", data, "Ăn uống: đã dùng 60%", "còn 400.000");
        assertAnswer(VI, "Mình đang nợ ai?", data, "Còn phải trả 300.000", "Nợ Bình 300.000", "quá hạn");
        assertAnswer(VI, "xin chào", data, "Bạn có thể hỏi");
        assertAnswer(VI, "thời tiết hôm nay", data, "Mình chưa hiểu");
    }

    @Test
    public void englishQuestionsGetEnglishAnswers() {
        ChatBot.Data data = data("Salary", "Food", "Transport");
        assertEquals(YearMonth.of(2026, 11), ChatBot.monthOf(EN, "how much did I spend last month", DEC));
        assertEquals(YearMonth.of(2025, 3), ChatBot.monthOf(EN, "spending in March 2025", DEC));
        assertEquals(DEC, ChatBot.monthOf(EN, "How does it compare with last month?", DEC));
        assertAnswer(EN, "How much did I spend this month?", data, "This month you spent 1.000.000", "earned 10.000.000");
        assertAnswer(EN, "how much did I spend on food", data, "spent 600.000", "on Food", "60%");
        assertAnswer(EN, "Which category cost the most?", data, "1. Food", "2. Transport");
        assertAnswer(EN, "How does it compare with last month?", data, "100% more than the month before");
        assertAnswer(EN, "How much is left in the food budget?", data, "Food: 60% used, 400.000", "left");
        assertAnswer(EN, "Who do I owe?", data, "To pay 300.000", "You owe Bình 300.000", "overdue");
        assertAnswer(EN, "hello", data, "You can ask me");
        assertAnswer(EN, "what is the weather", data, "I did not understand");
    }

    @Test
    public void eachLanguageReadsOnlyItsOwnWords() {
        ChatBot.Data data = data("Lương", "Ăn uống", "Đi lại");
        // "nợ" without accents is "no": an English sentence must not be read as a debt question.
        assertAnswer(EN, "no idea what I spent", data, "you spent 1.000.000");
        assertAnswer(VI, "how much did I spend", data, "Mình chưa hiểu");
    }

    private static void assertAnswer(Context context, String question, ChatBot.Data data, String... parts) {
        String answer = ChatBot.answer(context, question, DEC, TODAY, data).replace(' ', ' ');
        for (String part : parts) {
            assertTrue("\"" + question + "\" -> " + answer, answer.contains(part));
        }
    }

    private static Context in(String language) {
        Context app = ApplicationProvider.getApplicationContext();
        Configuration config = new Configuration(app.getResources().getConfiguration());
        config.setLocale(Locale.forLanguageTag(language));
        return app.createConfigurationContext(config);
    }

    private static ChatBot.Data data(String salary, String food, String transport) {
        List<ReportRow> rows = new ArrayList<>();
        rows.add(row(DEC, TransactionType.INCOME, salary, 10_000_000));
        rows.add(row(DEC, TransactionType.EXPENSE, food, 600_000));
        rows.add(row(DEC, TransactionType.EXPENSE, transport, 400_000));
        rows.add(row(DEC.minusMonths(1), TransactionType.EXPENSE, transport, 500_000));
        MonthReport report = new MonthReport(DEC, rows);

        BudgetProgress budget = new BudgetProgress();
        budget.budget = new BudgetEntity();
        budget.budget.limitAmount = 1_000_000;
        budget.budget.month = DEC.toString();
        budget.categoryName = food;
        budget.spent = 600_000;

        DebtProgress loan = new DebtProgress();
        loan.debt = new DebtEntity();
        loan.debt.type = DebtEntity.BORROW;
        loan.debt.personName = "Bình";
        loan.debt.amount = 500_000;
        loan.debt.dueDate = "2026-12-01";
        loan.paid = 200_000;

        return new ChatBot.Data(report, Collections.singletonList(budget), Collections.singletonList(loan),
                Collections.singletonList("Bạn đã tiết kiệm tốt."));
    }

    private static ReportRow row(YearMonth month, String type, String category, long amount) {
        ReportRow row = new ReportRow();
        row.date = month.atDay(2).atStartOfDay(DateRanges.ZONE).toInstant().toEpochMilli();
        row.type = type;
        row.categoryName = category;
        row.categoryColor = "#000000";
        row.amountVnd = amount;
        return row;
    }
}

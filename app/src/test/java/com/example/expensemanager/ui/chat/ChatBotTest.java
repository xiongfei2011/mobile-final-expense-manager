package com.example.expensemanager.ui.chat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.expensemanager.data.model.BudgetEntity;
import com.example.expensemanager.data.model.BudgetProgress;
import com.example.expensemanager.data.model.DebtEntity;
import com.example.expensemanager.data.model.DebtProgress;
import com.example.expensemanager.data.model.ReportRow;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.ui.report.MonthReport;
import com.example.expensemanager.util.DateRanges;

import org.junit.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ChatBotTest {
    private static final YearMonth DEC = YearMonth.of(2026, 12);
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 4);

    @Test
    public void theMonthComesFromTheQuestion() {
        assertEquals(DEC, ChatBot.monthOf("Tháng này chi bao nhiêu?", DEC));
        assertEquals(YearMonth.of(2026, 11), ChatBot.monthOf("tháng trước tiêu nhiều không", DEC));
        assertEquals(YearMonth.of(2026, 10), ChatBot.monthOf("Tháng 10 chi bao nhiêu", DEC));
        assertEquals(YearMonth.of(2025, 3), ChatBot.monthOf("tháng 3/2025 thì sao", DEC));
        assertEquals("A later month without a year is last year's",
                YearMonth.of(2025, 12), ChatBot.monthOf("tháng 12", YearMonth.of(2026, 5)));
    }

    @Test
    public void spendingIncomeAndOneCategory() {
        ChatBot.Data data = data();
        assertAnswer("Tháng này chi bao nhiêu?", data, "Tháng này bạn đã chi 1.000.000", "thu 10.000.000");
        assertAnswer("chi cho an uong bao nhieu", data, "Ăn uống 600.000", "60%");
        assertAnswer("Thu nhập tháng này?", data, "thu 10.000.000");
        assertAnswer("Tiết kiệm được bao nhiêu", data, "còn dư 9.000.000", "90% thu nhập");
    }

    @Test
    public void topCategoriesAndComparison() {
        ChatBot.Data data = data();
        assertAnswer("Danh mục nào tốn nhất?", data, "1. Ăn uống", "2. Đi lại");
        assertAnswer("So với tháng trước thế nào?", data, "nhiều hơn tháng trước 100%", "Ăn uống");
    }

    @Test
    public void budgetsDebtsAndHelp() {
        ChatBot.Data data = data();
        assertAnswer("Ngân sách ăn uống còn bao nhiêu?", data, "Ăn uống: đã dùng 60%", "còn 400.000");
        assertAnswer("Mình đang nợ ai?", data, "Còn phải trả 300.000", "Nợ Bình 300.000", "quá hạn");
        assertAnswer("xin chào", data, "Bạn có thể hỏi");
        assertAnswer("thời tiết hôm nay", data, "Mình chưa hiểu");
    }

    private static void assertAnswer(String question, ChatBot.Data data, String... parts) {
        String answer = ChatBot.answer(question, DEC, TODAY, data).replace(' ', ' ');
        for (String part : parts) {
            assertTrue("\"" + question + "\" -> " + answer, answer.contains(part));
        }
    }

    private static ChatBot.Data data() {
        List<ReportRow> rows = new ArrayList<>();
        rows.add(row(DEC, TransactionType.INCOME, "Lương", 10_000_000));
        rows.add(row(DEC, TransactionType.EXPENSE, "Ăn uống", 600_000));
        rows.add(row(DEC, TransactionType.EXPENSE, "Đi lại", 400_000));
        rows.add(row(DEC.minusMonths(1), TransactionType.EXPENSE, "Đi lại", 500_000));
        MonthReport report = new MonthReport(DEC, rows);

        BudgetProgress food = new BudgetProgress();
        food.budget = new BudgetEntity();
        food.budget.limitAmount = 1_000_000;
        food.budget.month = DEC.toString();
        food.categoryName = "Ăn uống";
        food.spent = 600_000;

        DebtProgress loan = new DebtProgress();
        loan.debt = new DebtEntity();
        loan.debt.type = DebtEntity.BORROW;
        loan.debt.personName = "Bình";
        loan.debt.amount = 500_000;
        loan.debt.dueDate = "2026-12-01";
        loan.paid = 200_000;

        return new ChatBot.Data(report, Collections.singletonList(food), Collections.singletonList(loan),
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

package com.example.expensemanager.ui.transaction;

import android.content.Context;

import com.example.expensemanager.R;
import com.example.expensemanager.data.model.ReportRow;
import com.example.expensemanager.data.model.TransactionEntity;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.data.repository.ReportRepository;
import com.example.expensemanager.ui.navigation.Screen;
import com.example.expensemanager.ui.reminder.DailyReminder;
import com.example.expensemanager.util.AppExecutors;
import com.example.expensemanager.util.MoneyUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

public final class UnusualExpense {
    static final long LOOKBACK_DAYS = 90;
    static final int MIN_HISTORY = 5;
    static final int TIMES_USUAL = 3;
    static final long MIN_GAP_VND = 100_000;
    private static final String CHANNEL = "unusual_expense";

    private UnusualExpense() {
    }

    static long usual(List<Long> earlier) {
        if (earlier.size() < MIN_HISTORY) {
            return -1;
        }
        List<Long> sorted = new ArrayList<>(earlier);
        Collections.sort(sorted);
        return sorted.get(sorted.size() / 2);
    }

    static boolean isUnusual(long amountVnd, long usual) {
        return usual > 0 && amountVnd >= usual * TIMES_USUAL && amountVnd - usual >= MIN_GAP_VND;
    }

    public static void checkAfterSave(Context context, TransactionEntity saved) {
        if (!TransactionType.EXPENSE.equals(saved.type) || saved.isHidden || saved.isDeleted) {
            return;
        }
        Context app = context.getApplicationContext();
        AppExecutors.getInstance().io().execute(() -> {
            List<Long> earlier = new ArrayList<>();
            String category = "";
            long from = saved.date - TimeUnit.DAYS.toMillis(LOOKBACK_DAYS);
            for (ReportRow row : ReportRepository.getInstance(app).getRows(from, saved.date)) {
                if (TransactionType.EXPENSE.equals(row.type) && saved.categoryId.equals(row.categoryId)) {
                    earlier.add(row.amountVnd);
                    category = row.categoryName;
                }
            }
            long usual = usual(earlier);
            if (!isUnusual(saved.amountVnd, usual)) {
                return;
            }
            String line = app.getString(R.string.unusual_expense_text, MoneyUtils.formatVND(saved.amountVnd),
                    category, saved.amountVnd / usual, MoneyUtils.formatVND(usual));
            DailyReminder.post(app, Collections.singletonList(line), CHANNEL, R.string.unusual_expense_channel,
                    saved.id.hashCode(), app.getString(R.string.unusual_expense_title), R.drawable.ic_transaction,
                    Screen.TRANSACTION);
        });
    }
}

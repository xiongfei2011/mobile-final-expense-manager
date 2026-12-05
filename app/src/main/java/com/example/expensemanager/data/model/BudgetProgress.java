package com.example.expensemanager.data.model;

import androidx.annotation.Nullable;
import androidx.room.Embedded;

import java.time.LocalDate;
import java.time.YearMonth;

public class BudgetProgress {
    public static final int WARNING_PERCENT = 80;

    @Embedded
    public BudgetEntity budget;

    @Nullable
    public String categoryName;

    public long spent;

    public long remaining() {
        return budget.limitAmount - spent;
    }

    public int percent() {
        return (int) (spent * 100 / budget.limitAmount);
    }

    public long dailyAllowance(LocalDate today) {
        YearMonth month = YearMonth.parse(budget.month);
        if (!month.equals(YearMonth.from(today))) {
            return -1;
        }
        int daysLeft = month.lengthOfMonth() - today.getDayOfMonth() + 1;
        return Math.max(0, remaining()) / daysLeft;
    }

    public static boolean crossesAlert(long before, long after, long limit) {
        boolean warningCrossed = before * 100 < limit * WARNING_PERCENT && after * 100 >= limit * WARNING_PERCENT;
        boolean limitCrossed = before < limit && after >= limit;
        return warningCrossed || limitCrossed;
    }
}

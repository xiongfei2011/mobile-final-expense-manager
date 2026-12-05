package com.example.expensemanager.data.model;

import androidx.annotation.Nullable;
import androidx.room.Embedded;

import java.time.LocalDate;
import java.time.YearMonth;

/** A budget with what has been spent against it in its month. Read-only, not a table. */
public class BudgetProgress {
    public static final int WARNING_PERCENT = 80;

    @Embedded
    public BudgetEntity budget;

    /** Null for a whole-month budget. */
    @Nullable
    public String categoryName;

    public long spent;

    public long remaining() {
        return budget.limitAmount - spent;
    }

    public int percent() {
        return (int) (spent * 100 / budget.limitAmount); // the repository never saves a limit <= 0
    }

    /**
     * How much can still be spent per day, today included, to stay within the limit: 0 once it is used up,
     * -1 when {@code today} is not in the budget's month (no advice for past or future months).
     */
    public long dailyAllowance(LocalDate today) {
        YearMonth month = YearMonth.parse(budget.month);
        if (!month.equals(YearMonth.from(today))) {
            return -1;
        }
        int daysLeft = month.lengthOfMonth() - today.getDayOfMonth() + 1;
        return Math.max(0, remaining()) / daysLeft;
    }

    /** True when going from {@code before} to {@code after} passed 80% or 100% of {@code limit}. */
    public static boolean crossesAlert(long before, long after, long limit) {
        boolean warningCrossed = before * 100 < limit * WARNING_PERCENT && after * 100 >= limit * WARNING_PERCENT;
        boolean limitCrossed = before < limit && after >= limit;
        return warningCrossed || limitCrossed;
    }
}

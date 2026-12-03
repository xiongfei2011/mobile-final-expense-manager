package com.example.expensemanager.data.model;

import androidx.annotation.Nullable;
import androidx.room.Embedded;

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

    /** True when going from {@code before} to {@code after} passed 80% or 100% of {@code limit}. */
    public static boolean crossesAlert(long before, long after, long limit) {
        boolean warningCrossed = before * 100 < limit * WARNING_PERCENT && after * 100 >= limit * WARNING_PERCENT;
        boolean limitCrossed = before < limit && after >= limit;
        return warningCrossed || limitCrossed;
    }
}

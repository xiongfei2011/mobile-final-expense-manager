package com.example.expensemanager.ui.report;

import androidx.annotation.Nullable;

import com.example.expensemanager.data.local.DefaultCategories;

import java.util.Set;

/**
 * The 50/30/20 rule, or the user's own split: how a month's income should be shared between
 * needs, wants and savings, next to how it actually was. Plain Java, so it is unit tested.
 */
public final class IncomePlan {
    public static final int NEEDS = 0;
    public static final int WANTS = 1;
    public static final int SAVINGS = 2;
    public static final int[] RULE_50_30_20 = {50, 30, 20};

    /** Default expense categories counted as needs; every other expense, custom ones included, is a want. */
    private static final Set<String> NEED_CATEGORIES = Set.of("sys_food", "sys_transport", "sys_bills",
            "sys_education", "sys_health", DefaultCategories.INTEREST_EXPENSE);

    public final int[] percents;
    public final long income;
    private final long needs;
    private final long wants;

    IncomePlan(int[] percents, long income, long needs, long wants) {
        this.percents = percents.clone();
        this.income = income;
        this.needs = needs;
        this.wants = wants;
    }

    public static boolean isNeed(@Nullable String categoryId) {
        return categoryId != null && NEED_CATEGORIES.contains(categoryId);
    }

    /** Three shares from 0 to 100 that add up to 100. */
    public static boolean isValid(int[] percents) {
        if (percents == null || percents.length != 3) {
            return false;
        }
        int sum = 0;
        for (int percent : percents) {
            if (percent < 0 || percent > 100) {
                return false;
            }
            sum += percent;
        }
        return sum == 100;
    }

    /** What the plan says {@code group} should get from this month's income. */
    public long target(int group) {
        return income * percents[group] / 100;
    }

    /** What {@code group} really got; savings are what is left of the income and go negative when overspent. */
    public long actual(int group) {
        if (group == NEEDS) {
            return needs;
        }
        return group == WANTS ? wants : income - needs - wants;
    }

    /** How far {@code group} is off the plan in the bad direction (spent too much, saved too little); 0 when on plan. */
    public long overBy(int group) {
        long off = group == SAVINGS ? target(group) - actual(group) : actual(group) - target(group);
        return Math.max(0, off);
    }
}

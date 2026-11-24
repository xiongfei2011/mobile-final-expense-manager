package com.example.expensemanager.data.model;

/**
 * Values stored in {@code transactions.type} and {@code categories.type}.
 * Stored as plain strings so the database stays readable and stable.
 */
public final class TransactionType {
    public static final String INCOME = "INCOME";
    public static final String EXPENSE = "EXPENSE";

    private TransactionType() {
    }

    public static boolean isValid(String type) {
        return INCOME.equals(type) || EXPENSE.equals(type);
    }
}

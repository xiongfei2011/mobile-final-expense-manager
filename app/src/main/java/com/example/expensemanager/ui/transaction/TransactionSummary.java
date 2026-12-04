package com.example.expensemanager.ui.transaction;

/**
 * Aggregated totals for a list of transactions.
 */
public final class TransactionSummary {
    public final double totalIncome;
    public final double totalExpense;
    public final double balance;
    public final int count;

    public TransactionSummary(double totalIncome, double totalExpense, int count) {
        this.totalIncome = totalIncome;
        this.totalExpense = totalExpense;
        this.balance = totalIncome - totalExpense;
        this.count = count;
    }
}

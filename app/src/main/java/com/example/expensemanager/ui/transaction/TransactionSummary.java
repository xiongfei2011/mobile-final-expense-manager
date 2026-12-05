package com.example.expensemanager.ui.transaction;

/** Totals of a list of transactions, in VND. */
public final class TransactionSummary {
    public final long totalIncome;
    public final long totalExpense;
    public final long balance;
    public final int count;

    public TransactionSummary(long totalIncome, long totalExpense, int count) {
        this.totalIncome = totalIncome;
        this.totalExpense = totalExpense;
        this.balance = totalIncome - totalExpense;
        this.count = count;
    }
}

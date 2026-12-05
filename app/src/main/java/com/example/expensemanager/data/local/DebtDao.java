package com.example.expensemanager.data.local;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.expensemanager.data.model.DebtEntity;
import com.example.expensemanager.data.model.DebtPaymentEntity;
import com.example.expensemanager.data.model.DebtProgress;

import java.util.List;

@Dao
public interface DebtDao {
    String PROGRESS = "SELECT d.*, COALESCE(SUM(p.amount), 0) AS paid, MAX(p.paidDate) AS lastPaidDate"
            + " FROM debts d LEFT JOIN debt_payments p ON p.debtId = d.id AND p.isDeleted = 0"
            + " WHERE d.userId = :userId AND d.isDeleted = 0 GROUP BY d.id";
    // Open debts first, the nearest due date first; finished ones last.
    String ORDER = " ORDER BY d.amount <= COALESCE(SUM(p.amount), 0), d.dueDate IS NULL, d.dueDate, d.createdAt";

    @Query(PROGRESS + ORDER)
    LiveData<List<DebtProgress>> observeProgress(String userId);

    @Query(PROGRESS + ORDER)
    List<DebtProgress> getProgress(String userId);

    @Nullable
    @Query("SELECT d.*, COALESCE(SUM(p.amount), 0) AS paid, MAX(p.paidDate) AS lastPaidDate"
            + " FROM debts d LEFT JOIN debt_payments p ON p.debtId = d.id AND p.isDeleted = 0"
            + " WHERE d.id = :id AND d.isDeleted = 0 GROUP BY d.id")
    DebtProgress findProgress(String id);

    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insert(DebtEntity debt);

    @Update
    void update(DebtEntity debt);

    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insertPayment(DebtPaymentEntity payment);

    /** The interest transactions first: they are found through the payments. */
    @Query("UPDATE transactions SET isDeleted = 1, updatedAt = :now WHERE isDeleted = 0"
            + " AND id IN (SELECT transactionId FROM debt_payments WHERE debtId = :debtId)")
    void softDeleteInterestTransactions(String debtId, long now);

    @Query("UPDATE debt_payments SET isDeleted = 1, updatedAt = :now WHERE debtId = :debtId AND isDeleted = 0")
    void softDeletePayments(String debtId, long now);

    @Query("SELECT * FROM debt_payments WHERE debtId = :debtId AND isDeleted = 0 ORDER BY paidDate DESC")
    List<DebtPaymentEntity> getPayments(String debtId);
}

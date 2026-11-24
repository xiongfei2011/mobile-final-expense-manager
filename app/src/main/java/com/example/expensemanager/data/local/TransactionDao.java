package com.example.expensemanager.data.local;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.expensemanager.data.model.TransactionEntity;

import java.util.List;

/**
 * Database access for transactions. Every time range is half-open: {@code date >= from AND date < to}
 * (docs/data-model.md, section 6.2).
 */
@Dao
public interface TransactionDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insert(TransactionEntity transaction);

    @Update
    void update(TransactionEntity transaction);

    @Nullable
    @Query("SELECT * FROM transactions WHERE id = :id")
    TransactionEntity findById(String id);

    /** Transactions shown in lists: not deleted and not hidden, newest first. */
    @Query("SELECT * FROM transactions WHERE userId = :userId AND isDeleted = 0 AND isHidden = 0"
            + " AND date >= :from AND date < :to ORDER BY date DESC, createdAt DESC")
    LiveData<List<TransactionEntity>> observeVisibleInRange(String userId, long from, long to);

    @Query("SELECT * FROM transactions WHERE userId = :userId AND isDeleted = 0 AND isHidden = 0"
            + " AND date >= :from AND date < :to ORDER BY date DESC, createdAt DESC")
    List<TransactionEntity> getVisibleInRange(String userId, long from, long to);

    /** Total in VND for one type. Hidden transactions are counted (section 3.4). */
    @Query("SELECT COALESCE(SUM(amountVnd), 0) FROM transactions WHERE userId = :userId"
            + " AND type = :type AND isDeleted = 0 AND date >= :from AND date < :to")
    LiveData<Long> observeTotal(String userId, String type, long from, long to);

    @Query("SELECT COALESCE(SUM(amountVnd), 0) FROM transactions WHERE userId = :userId"
            + " AND type = :type AND isDeleted = 0 AND date >= :from AND date < :to")
    long getTotal(String userId, String type, long from, long to);

    /** Spending counted against a budget; a null category means every expense. */
    @Query("SELECT COALESCE(SUM(amountVnd), 0) FROM transactions WHERE userId = :userId"
            + " AND type = 'EXPENSE' AND isDeleted = 0 AND date >= :from AND date < :to"
            + " AND (:categoryId IS NULL OR categoryId = :categoryId)")
    LiveData<Long> observeExpense(String userId, @Nullable String categoryId, long from, long to);

    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :categoryId AND isDeleted = 0")
    int countByCategory(String categoryId);

    /** Used when a category in use is deleted (section 4.2). */
    @Query("UPDATE transactions SET categoryId = :toCategoryId, updatedAt = :now"
            + " WHERE categoryId = :fromCategoryId")
    void moveToCategory(String fromCategoryId, String toCategoryId, long now);
}

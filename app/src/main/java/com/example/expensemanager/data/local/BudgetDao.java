package com.example.expensemanager.data.local;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.expensemanager.data.model.BudgetEntity;
import com.example.expensemanager.data.model.BudgetProgress;

import java.util.List;

@Dao
public interface BudgetDao {
    /** Same expense rule as the month totals: a null budget category means every expense. */
    String PROGRESS = "SELECT b.*, c.name AS categoryName,"
            + " (SELECT COALESCE(SUM(t.amountVnd), 0) FROM transactions t"
            + "  WHERE t.userId = b.userId AND t.type = 'EXPENSE' AND t.isDeleted = 0"
            + "  AND t.date >= :from AND t.date < :to"
            + "  AND (b.categoryId IS NULL OR t.categoryId = b.categoryId)) AS spent"
            + " FROM budgets b LEFT JOIN categories c ON c.id = b.categoryId"
            + " WHERE b.userId = :userId AND b.month = :month AND b.isDeleted = 0"
            + " ORDER BY b.categoryId IS NOT NULL, b.createdAt";

    @Query(PROGRESS)
    LiveData<List<BudgetProgress>> observeProgress(String userId, String month, long from, long to);

    @Query(PROGRESS)
    List<BudgetProgress> getProgress(String userId, String month, long from, long to);

    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insert(BudgetEntity budget);

    @Update
    void update(BudgetEntity budget);

    @Nullable
    @Query("SELECT * FROM budgets WHERE id = :id")
    BudgetEntity findById(String id);

    @Query("SELECT * FROM budgets WHERE userId = :userId AND month = :month AND isDeleted = 0"
            + " ORDER BY categoryId IS NOT NULL, createdAt")
    LiveData<List<BudgetEntity>> observePersonalByMonth(String userId, String month);

    @Query("SELECT * FROM budgets WHERE userId = :userId AND month = :month AND isDeleted = 0"
            + " ORDER BY categoryId IS NOT NULL, createdAt")
    List<BudgetEntity> getPersonalByMonth(String userId, String month);

    @Query("SELECT COUNT(*) FROM budgets WHERE isDeleted = 0 AND id != :excludeId"
            + " AND userId IS :userId AND groupId IS :groupId"
            + " AND categoryId IS :categoryId AND month = :month")
    int countDuplicates(@Nullable String userId, @Nullable String groupId,
                        @Nullable String categoryId, String month, String excludeId);

    @Query("UPDATE budgets SET isDeleted = 1, updatedAt = :now"
            + " WHERE categoryId = :categoryId AND isDeleted = 0")
    void softDeleteByCategory(String categoryId, long now);
}

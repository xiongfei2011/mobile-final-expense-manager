package com.example.expensemanager.data.local;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.expensemanager.data.model.BudgetEntity;

import java.util.List;

@Dao
public interface BudgetDao {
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

    /**
     * Finds another active budget for the same owner, category and month.
     * {@code IS} compares NULL values as equal, unlike {@code =}.
     */
    @Query("SELECT COUNT(*) FROM budgets WHERE isDeleted = 0 AND id != :excludeId"
            + " AND userId IS :userId AND groupId IS :groupId"
            + " AND categoryId IS :categoryId AND month = :month")
    int countDuplicates(@Nullable String userId, @Nullable String groupId,
                        @Nullable String categoryId, String month, String excludeId);

    /** Used when a category in use is deleted (section 4.2). */
    @Query("UPDATE budgets SET isDeleted = 1, updatedAt = :now"
            + " WHERE categoryId = :categoryId AND isDeleted = 0")
    void softDeleteByCategory(String categoryId, long now);
}

package com.example.expensemanager.data.local;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.expensemanager.data.model.ReminderEntity;
import com.example.expensemanager.data.model.ReminderWithCategory;

import java.util.List;

@Dao
public interface ReminderDao {
    // Active ones first, the nearest due date first.
    String ALL = "SELECT r.*, c.name AS categoryName FROM reminders r LEFT JOIN categories c ON c.id = r.categoryId"
            + " WHERE r.userId = :userId AND r.isDeleted = 0 ORDER BY r.isActive DESC, r.dueDate, r.createdAt";

    @Query(ALL)
    LiveData<List<ReminderWithCategory>> observeAll(String userId);

    @Query(ALL)
    List<ReminderWithCategory> getAll(String userId);

    @Nullable
    @Query("SELECT * FROM reminders WHERE id = :id AND isDeleted = 0")
    ReminderEntity findById(String id);

    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insert(ReminderEntity reminder);

    @Update
    void update(ReminderEntity reminder);

    @Query("UPDATE reminders SET categoryId = :toCategoryId, updatedAt = :now"
            + " WHERE categoryId = :fromCategoryId AND isDeleted = 0")
    void moveToCategory(String fromCategoryId, String toCategoryId, long now);
}

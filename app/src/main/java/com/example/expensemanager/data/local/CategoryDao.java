package com.example.expensemanager.data.local;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.expensemanager.data.model.CategoryEntity;

import java.util.List;

@Dao
public interface CategoryDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insert(CategoryEntity category);

    @Update
    void update(CategoryEntity category);

    /** updatedAt stays: the name of a default category is only how it is shown, not a change to sync. */
    @Query("UPDATE categories SET name = :name WHERE id = :id AND userId IS NULL AND name != :name")
    int renameDefault(String id, String name);

    @Nullable
    @Query("SELECT * FROM categories WHERE id = :id")
    CategoryEntity findById(String id);

    @Query("SELECT * FROM categories WHERE isDeleted = 0 AND type = :type"
            + " AND (userId IS NULL OR userId = :userId)"
            + " ORDER BY userId IS NOT NULL, name")
    LiveData<List<CategoryEntity>> observeByType(String userId, String type);

    @Query("SELECT * FROM categories WHERE isDeleted = 0 AND type = :type"
            + " AND (userId IS NULL OR userId = :userId)"
            + " ORDER BY userId IS NOT NULL, name")
    List<CategoryEntity> getByType(String userId, String type);
}

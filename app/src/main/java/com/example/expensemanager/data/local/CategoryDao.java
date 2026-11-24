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

/**
 * Database access for categories. Only repositories call this; screens never do.
 * Methods returning LiveData run on Room's background thread; the others must be
 * called from a background thread.
 */
@Dao
public interface CategoryDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insert(CategoryEntity category);

    @Update
    void update(CategoryEntity category);

    @Nullable
    @Query("SELECT * FROM categories WHERE id = :id")
    CategoryEntity findById(String id);

    /** Default categories first, then the user's own, both sorted by name. */
    @Query("SELECT * FROM categories WHERE isDeleted = 0 AND type = :type"
            + " AND (userId IS NULL OR userId = :userId)"
            + " ORDER BY userId IS NOT NULL, name")
    LiveData<List<CategoryEntity>> observeByType(String userId, String type);

    @Query("SELECT * FROM categories WHERE isDeleted = 0 AND type = :type"
            + " AND (userId IS NULL OR userId = :userId)"
            + " ORDER BY userId IS NOT NULL, name")
    List<CategoryEntity> getByType(String userId, String type);
}

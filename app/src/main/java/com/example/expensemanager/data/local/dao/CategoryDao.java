package com.example.expensemanager.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Update;
import com.example.expensemanager.data.local.entity.Category;
import java.util.List;

@Dao
public interface CategoryDao {
    @Query("SELECT * FROM categories WHERE type = :type ORDER BY isDefault DESC, name ASC")
    LiveData<List<Category>> getCategoriesByType(String type);

    @Query("SELECT * FROM categories ORDER BY type ASC, isDefault DESC, name ASC")
    LiveData<List<Category>> getAllCategories();

    @Query("SELECT COUNT(*) FROM categories WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) AND type = :type AND id != :excludeId")
    int countDuplicateName(String name, String type, long excludeId);

    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :categoryId")
    int countTransactionsInCategory(long categoryId);

    @Query("UPDATE transactions SET categoryId = :targetCategoryId WHERE categoryId = :oldCategoryId")
    void migrateTransactions(long oldCategoryId, long targetCategoryId);

    @Insert
    long insert(Category category);

    @Update
    void update(Category category);

    @Delete
    void delete(Category category);

    @Transaction
    default void migrateAndDeleteCategory(Category oldCategory, long targetCategoryId) {
        migrateTransactions(oldCategory.id, targetCategoryId);
        delete(oldCategory);
    }
}
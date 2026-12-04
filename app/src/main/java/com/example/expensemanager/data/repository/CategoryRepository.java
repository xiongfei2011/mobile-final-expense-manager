package com.example.expensemanager.data.repository;

import android.app.Application;
import androidx.lifecycle.LiveData;
import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.data.local.dao.CategoryDao;
import com.example.expensemanager.data.local.entity.Category;
import java.util.List;

public class CategoryRepository {
    private final CategoryDao categoryDao;

    public interface OperationCallback {
        void onSuccess();
        void onError(String message);
    }

    public interface DeleteCheckCallback {
        void onCanDeleteDirectly();
        void onRequireMigration(int transactionCount);
    }

    public CategoryRepository(Application application) {
        AppDatabase db = AppDatabase.getDatabase(application);
        this.categoryDao = db.categoryDao();
    }

    public LiveData<List<Category>> getCategoriesByType(String type) {
        return categoryDao.getCategoriesByType(type);
    }

    public LiveData<List<Category>> getAllCategories() {
        return categoryDao.getAllCategories();
    }

    public void addCategory(String rawName, String type, OperationCallback callback) {
        String name = rawName == null ? "" : rawName.trim();
        if (name.isEmpty()) {
            callback.onError("Tên danh mục không được để trống.");
            return;
        }

        AppDatabase.databaseWriteExecutor.execute(() -> {
            if (categoryDao.countDuplicateName(name, type, -1) > 0) {
                callback.onError("Danh mục '" + name + "' đã tồn tại trong mục này.");
            } else {
                categoryDao.insert(new Category(name, type, false));
                callback.onSuccess();
            }
        });
    }

    public void renameCategory(Category category, String newRawName, OperationCallback callback) {
        String newName = newRawName == null ? "" : newRawName.trim();
        if (newName.isEmpty()) {
            callback.onError("Tên danh mục không được để trống.");
            return;
        }

        AppDatabase.databaseWriteExecutor.execute(() -> {
            if (categoryDao.countDuplicateName(newName, category.type, category.id) > 0) {
                callback.onError("Tên danh mục '" + newName + "' đã được sử dụng.");
            } else {
                category.name = newName;
                categoryDao.update(category);
                callback.onSuccess();
            }
        });
    }

    public void checkBeforeDelete(Category category, DeleteCheckCallback callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            int count = categoryDao.countTransactionsInCategory(category.id);
            if (count > 0) {
                callback.onRequireMigration(count);
            } else {
                callback.onCanDeleteDirectly();
            }
        });
    }

    public void deleteCategoryDirectly(Category category, OperationCallback callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            categoryDao.delete(category);
            callback.onSuccess();
        });
    }

    public void migrateAndDelete(Category oldCategory, long targetCategoryId, OperationCallback callback) {
        if (oldCategory.id == targetCategoryId) {
            callback.onError("Vui lòng chọn danh mục thay thế khác.");
            return;
        }
        AppDatabase.databaseWriteExecutor.execute(() -> {
            categoryDao.migrateAndDeleteCategory(oldCategory, targetCategoryId);
            callback.onSuccess();
        });
    }
}
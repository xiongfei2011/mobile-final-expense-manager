package com.example.expensemanager.data.repository;

import com.example.expensemanager.R;
import com.example.expensemanager.ExpenseApp;
import android.content.Context;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.data.local.CategoryDao;
import com.example.expensemanager.data.local.DefaultCategories;
import com.example.expensemanager.data.model.CategoryEntity;
import com.example.expensemanager.data.model.LocalUser;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.util.AppExecutors;

import java.util.List;
import java.util.Locale;

public class CategoryRepository extends BaseRepository {
    private static final Locale VIETNAMESE = Locale.forLanguageTag("vi-VN");
    private static volatile CategoryRepository instance;

    private final CategoryDao dao;

    public CategoryRepository(AppDatabase db, AppExecutors executors) {
        super(db, executors);
        this.dao = db.categoryDao();
    }

    public static CategoryRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (CategoryRepository.class) {
                if (instance == null) {
                    instance = new CategoryRepository(
                            AppDatabase.getInstance(context), AppExecutors.getInstance());
                }
            }
        }
        return instance;
    }

    public LiveData<List<CategoryEntity>> observeByType(String type) {
        return dao.observeByType(LocalUser.ID, type);
    }

    public void add(CategoryEntity category, @Nullable RepositoryCallback<CategoryEntity> callback) {
        long now = now();
        category.id = newId();
        category.userId = LocalUser.ID;
        category.name = category.name.trim();
        category.createdAt = now;
        category.updatedAt = now;
        category.isDeleted = false;
        runInBackground(() -> {
            validate(category);
            dao.insert(category);
            return category;
        }, callback);
    }

    public void update(CategoryEntity category, @Nullable RepositoryCallback<CategoryEntity> callback) {
        category.name = category.name.trim();
        category.updatedAt = now();
        runInBackground(() -> {
            CategoryEntity saved = requireEditable(category.id);
            require(saved.type.equals(category.type), ExpenseApp.text(R.string.err_category_type_locked));
            category.userId = saved.userId;
            category.createdAt = saved.createdAt;
            category.isDeleted = false;
            validate(category);
            dao.update(category);
            return category;
        }, callback);
    }

    public void delete(String categoryId, @Nullable RepositoryCallback<Void> callback) {
        runInBackground(() -> {
            CategoryEntity category = requireEditable(categoryId);
            long now = now();
            db.transactionDao().moveToCategory(categoryId, DefaultCategories.otherFor(category.type), now);
            db.reminderDao().moveToCategory(categoryId, DefaultCategories.otherFor(category.type), now);
            db.budgetDao().softDeleteByCategory(categoryId, now);
            category.isDeleted = true;
            category.updatedAt = now;
            dao.update(category);
            return null;
        }, callback);
    }

    private CategoryEntity requireEditable(String categoryId) {
        CategoryEntity saved = dao.findById(categoryId);
        require(saved != null && !saved.isDeleted, ExpenseApp.text(R.string.err_category_missing));
        require(!saved.isDefault(), ExpenseApp.text(R.string.err_category_default));
        return saved;
    }

    private void validate(CategoryEntity category) {
        require(TransactionType.isValid(category.type), ExpenseApp.text(R.string.err_category_type));
        require(!category.name.isEmpty() && category.name.length() <= 30,
                ExpenseApp.text(R.string.err_category_name_length));
        String name = category.name.toLowerCase(VIETNAMESE);
        for (CategoryEntity other : dao.getByType(LocalUser.ID, category.type)) {
            require(other.id.equals(category.id) || !other.name.toLowerCase(VIETNAMESE).equals(name),
                    ExpenseApp.text(R.string.err_category_exists, category.name));
        }
    }
}

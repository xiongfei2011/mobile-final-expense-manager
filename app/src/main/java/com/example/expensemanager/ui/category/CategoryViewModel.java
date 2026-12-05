package com.example.expensemanager.ui.category;

import com.example.expensemanager.R;
import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.expensemanager.data.model.CategoryEntity;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.data.repository.CategoryRepository;
import com.example.expensemanager.data.repository.RepositoryCallback;

import java.util.List;

public class CategoryViewModel extends AndroidViewModel {
    private final CategoryRepository repository;
    private final MutableLiveData<String> currentType = new MutableLiveData<>(TransactionType.EXPENSE);
    private final LiveData<List<CategoryEntity>> categories;
    private final MutableLiveData<String> toastMessage = new MutableLiveData<>();

    public CategoryViewModel(@NonNull Application application) {
        super(application);
        repository = CategoryRepository.getInstance(application);
        categories = Transformations.switchMap(currentType, repository::observeByType);
    }

    public void setCategoryType(String type) {
        currentType.setValue(type);
    }

    public String getCurrentTypeValue() {
        return currentType.getValue() != null ? currentType.getValue() : TransactionType.EXPENSE;
    }

    public LiveData<List<CategoryEntity>> getCategories() {
        return categories;
    }

    public LiveData<String> getToastMessage() {
        return toastMessage;
    }

    public void addCategory(String name) {
        CategoryEntity category = new CategoryEntity();
        category.name = name;
        category.type = getCurrentTypeValue();
        category.icon = "ic_category_other";
        category.color = "#94A3B8";
        repository.add(category, report(R.string.category_added));
    }

    public void renameCategory(CategoryEntity category, String newName) {
        // A copy, so the item the list still shows is not changed before the database is.
        CategoryEntity renamed = new CategoryEntity();
        renamed.id = category.id;
        renamed.type = category.type;
        renamed.icon = category.icon;
        renamed.color = category.color;
        renamed.name = newName;
        repository.update(renamed, report(R.string.category_renamed));
    }

    /** Moves its transactions to "Khác" and removes its budgets (docs/data-model.md, section 4.2). */
    public void deleteCategory(CategoryEntity category) {
        repository.delete(category.id, report(R.string.category_deleted));
    }

    private <T> RepositoryCallback<T> report(int successMessage) {
        return new RepositoryCallback<T>() {
            @Override
            public void onSuccess(T result) {
                toastMessage.setValue(getApplication().getString(successMessage));
            }

            @Override
            public void onError(Exception error) {
                toastMessage.setValue(error.getMessage());
            }
        };
    }
}

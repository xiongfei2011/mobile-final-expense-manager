package com.example.expensemanager.ui.category;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import com.example.expensemanager.data.local.entity.Category;
import com.example.expensemanager.data.repository.CategoryRepository;
import com.example.expensemanager.util.Constants;
import java.util.List;

public class CategoryViewModel extends AndroidViewModel {
    private final CategoryRepository repository;
    private final MutableLiveData<String> currentType = new MutableLiveData<>(Constants.TYPE_EXPENSE);
    private final LiveData<List<Category>> categories;
    private final MutableLiveData<String> toastMessage = new MutableLiveData<>();

    public CategoryViewModel(@NonNull Application application) {
        super(application);
        repository = new CategoryRepository(application);
        categories = Transformations.switchMap(currentType, repository::getCategoriesByType);
    }

    public void setCategoryType(String type) {
        currentType.setValue(type);
    }

    public String getCurrentTypeValue() {
        return currentType.getValue() != null ? currentType.getValue() : Constants.TYPE_EXPENSE;
    }

    public LiveData<List<Category>> getCategories() {
        return categories;
    }

    public LiveData<List<Category>> getAllCategories() {
        return repository.getAllCategories();
    }

    public LiveData<String> getToastMessage() {
        return toastMessage;
    }

    public void addCategory(String name) {
        repository.addCategory(name, getCurrentTypeValue(), new CategoryRepository.OperationCallback() {
            @Override
            public void onSuccess() {
                toastMessage.postValue("Đã thêm danh mục thành công");
            }

            @Override
            public void onError(String message) {
                toastMessage.postValue(message);
            }
        });
    }

    public void renameCategory(Category category, String newName) {
        repository.renameCategory(category, newName, new CategoryRepository.OperationCallback() {
            @Override
            public void onSuccess() {
                toastMessage.postValue("Đã cập nhật tên danh mục");
            }

            @Override
            public void onError(String message) {
                toastMessage.postValue(message);
            }
        });
    }

    public void checkDeleteCategory(Category category, CategoryRepository.DeleteCheckCallback callback) {
        repository.checkBeforeDelete(category, callback);
    }

    public void deleteDirectly(Category category) {
        repository.deleteCategoryDirectly(category, new CategoryRepository.OperationCallback() {
            @Override
            public void onSuccess() {
                toastMessage.postValue("Đã xóa danh mục");
            }

            @Override
            public void onError(String message) {
                toastMessage.postValue(message);
            }
        });
    }

    public void migrateAndDelete(Category oldCategory, long targetCategoryId) {
        repository.migrateAndDelete(oldCategory, targetCategoryId, new CategoryRepository.OperationCallback() {
            @Override
            public void onSuccess() {
                toastMessage.postValue("Đã chuyển giao dịch và xóa danh mục");
            }

            @Override
            public void onError(String message) {
                toastMessage.postValue(message);
            }
        });
    }
}
package com.example.expensemanager.ui.budget;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.expensemanager.data.model.BudgetEntity;
import com.example.expensemanager.data.model.BudgetProgress;
import com.example.expensemanager.data.model.CategoryEntity;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.data.repository.BudgetRepository;
import com.example.expensemanager.data.repository.CategoryRepository;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.util.DateRanges;

import java.time.YearMonth;
import java.util.List;

/** Shared by the Budget tab and its edit dialog; keeps the chosen month across rotation. */
public class BudgetViewModel extends AndroidViewModel {
    private final BudgetRepository repository;
    private final MutableLiveData<YearMonth> month = new MutableLiveData<>(YearMonth.now(DateRanges.ZONE));
    private final LiveData<List<BudgetProgress>> budgets;
    private final LiveData<List<CategoryEntity>> expenseCategories;

    public BudgetViewModel(@NonNull Application application) {
        super(application);
        repository = BudgetRepository.getInstance(application);
        budgets = Transformations.switchMap(month, repository::observeProgress);
        expenseCategories = CategoryRepository.getInstance(application).observeByType(TransactionType.EXPENSE);
    }

    public LiveData<YearMonth> getMonth() {
        return month;
    }

    public YearMonth getMonthValue() {
        return month.getValue();
    }

    public LiveData<List<BudgetProgress>> getBudgets() {
        return budgets;
    }

    public LiveData<List<CategoryEntity>> getExpenseCategories() {
        return expenseCategories;
    }

    public void moveMonth(int months) {
        month.setValue(getMonthValue().plusMonths(months));
    }

    /** Adds a budget when {@code budgetId} is null, otherwise updates it. A null category means the whole month. */
    public void save(@Nullable String budgetId, String budgetMonth, @Nullable String categoryId, long limit,
                     RepositoryCallback<BudgetEntity> callback) {
        BudgetEntity budget = new BudgetEntity();
        budget.month = budgetMonth;
        budget.categoryId = categoryId;
        budget.limitAmount = limit;
        if (budgetId == null) {
            repository.add(budget, callback);
        } else {
            budget.id = budgetId;
            repository.update(budget, callback);
        }
    }

    public void delete(String budgetId, RepositoryCallback<Void> callback) {
        repository.delete(budgetId, callback);
    }
}

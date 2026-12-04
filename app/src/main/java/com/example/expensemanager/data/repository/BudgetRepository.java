package com.example.expensemanager.data.repository;

import android.content.Context;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.data.model.BudgetEntity;
import com.example.expensemanager.util.AppExecutors;

import java.time.YearMonth;
import java.util.Collections;
import java.util.List;

/**
 * Placeholder stub for BudgetRepository until BudgetEntity/BudgetDao from dev
 * are integrated into {@link AppDatabase}.
 */
public class BudgetRepository extends BaseRepository {
    private static volatile BudgetRepository instance;

    public BudgetRepository(AppDatabase db, AppExecutors executors) {
        super(db, executors);
    }

    public static BudgetRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (BudgetRepository.class) {
                if (instance == null) {
                    instance = new BudgetRepository(
                            AppDatabase.getDatabase(context), AppExecutors.getInstance());
                }
            }
        }
        return instance;
    }

    public LiveData<List<BudgetEntity>> observeMonth(YearMonth month) {
        return new MutableLiveData<>(Collections.emptyList());
    }

    public LiveData<Long> observeSpent(BudgetEntity budget) {
        return new MutableLiveData<>(0L);
    }

    public void add(BudgetEntity budget, @Nullable RepositoryCallback<BudgetEntity> callback) {
        if (callback != null) {
            callback.onError(new UnsupportedOperationException(
                    "Budget storage is not enabled in the current AppDatabase schema."));
        }
    }

    public void update(BudgetEntity budget, @Nullable RepositoryCallback<BudgetEntity> callback) {
        if (callback != null) {
            callback.onError(new UnsupportedOperationException(
                    "Budget storage is not enabled in the current AppDatabase schema."));
        }
    }

    public void delete(String budgetId, @Nullable RepositoryCallback<Void> callback) {
        if (callback != null) {
            callback.onError(new UnsupportedOperationException(
                    "Budget storage is not enabled in the current AppDatabase schema."));
        }
    }
}

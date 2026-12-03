package com.example.expensemanager.ui.dashboard;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import com.example.expensemanager.data.model.BudgetProgress;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.data.model.TransactionWithDetails;
import com.example.expensemanager.data.repository.BudgetRepository;
import com.example.expensemanager.data.repository.TransactionRepository;
import com.example.expensemanager.util.DateRanges;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/** The overview of the current month, built only from queries the other tabs already use. */
public class DashboardViewModel extends AndroidViewModel {
    static final int RECENT_COUNT = 5;

    private final YearMonth month = YearMonth.now(DateRanges.ZONE);
    private final LiveData<Long> income;
    private final LiveData<Long> expense;
    private final LiveData<List<BudgetProgress>> budgetsNeedingAttention;
    private final LiveData<List<TransactionWithDetails>> recentTransactions;

    public DashboardViewModel(@NonNull Application application) {
        super(application);
        TransactionRepository transactions = TransactionRepository.getInstance(application);
        income = transactions.observeMonthTotal(TransactionType.INCOME, month);
        expense = transactions.observeMonthTotal(TransactionType.EXPENSE, month);
        budgetsNeedingAttention = Transformations.map(
                BudgetRepository.getInstance(application).observeProgress(month), all -> {
                    List<BudgetProgress> warned = new ArrayList<>();
                    for (BudgetProgress progress : all) {
                        if (progress.percent() >= BudgetProgress.WARNING_PERCENT) {
                            warned.add(progress);
                        }
                    }
                    return warned;
                });
        // shortcut: loads every visible transaction and keeps the newest few; add a LIMIT query if the list gets slow.
        recentTransactions = Transformations.map(transactions.observeWithDetails(null),
                all -> new ArrayList<>(all.subList(0, Math.min(RECENT_COUNT, all.size()))));
    }

    public YearMonth getMonth() {
        return month;
    }

    public LiveData<Long> getIncome() {
        return income;
    }

    public LiveData<Long> getExpense() {
        return expense;
    }

    public LiveData<List<BudgetProgress>> getBudgetsNeedingAttention() {
        return budgetsNeedingAttention;
    }

    public LiveData<List<TransactionWithDetails>> getRecentTransactions() {
        return recentTransactions;
    }
}

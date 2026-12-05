package com.example.expensemanager.data.repository;

import com.example.expensemanager.R;
import com.example.expensemanager.ExpenseApp;
import android.content.Context;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.data.local.BudgetDao;
import com.example.expensemanager.data.model.BudgetEntity;
import com.example.expensemanager.data.model.BudgetProgress;
import com.example.expensemanager.data.model.CategoryEntity;
import com.example.expensemanager.data.model.LocalUser;
import com.example.expensemanager.data.model.TransactionEntity;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.util.AppExecutors;
import com.example.expensemanager.util.DateRanges;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class BudgetRepository extends BaseRepository {
    private static volatile BudgetRepository instance;

    private final BudgetDao dao;

    public BudgetRepository(AppDatabase db, AppExecutors executors) {
        super(db, executors);
        this.dao = db.budgetDao();
    }

    public static BudgetRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (BudgetRepository.class) {
                if (instance == null) {
                    instance = new BudgetRepository(
                            AppDatabase.getInstance(context), AppExecutors.getInstance());
                }
            }
        }
        return instance;
    }

    public LiveData<List<BudgetEntity>> observeMonth(YearMonth month) {
        return dao.observePersonalByMonth(LocalUser.ID, month.toString());
    }

    public LiveData<List<BudgetProgress>> observeProgress(YearMonth month) {
        DateRanges.Range range = DateRanges.month(month);
        return dao.observeProgress(LocalUser.ID, month.toString(), range.from, range.to);
    }

    /** The budgets that this just-saved transaction pushed past 80% or 100%; empty for income. */
    public void findCrossedBy(TransactionEntity saved, RepositoryCallback<List<BudgetProgress>> callback) {
        YearMonth month = DateRanges.monthOf(saved.date);
        DateRanges.Range range = DateRanges.month(month);
        runInBackground(() -> {
            List<BudgetProgress> crossed = new ArrayList<>();
            if (!TransactionType.EXPENSE.equals(saved.type)) {
                return crossed;
            }
            for (BudgetProgress progress : dao.getProgress(LocalUser.ID, month.toString(), range.from, range.to)) {
                boolean covers = progress.budget.categoryId == null
                        || progress.budget.categoryId.equals(saved.categoryId);
                if (covers && BudgetProgress.crossesAlert(progress.spent - saved.amountVnd,
                        progress.spent, progress.budget.limitAmount)) {
                    crossed.add(progress);
                }
            }
            return crossed;
        }, callback);
    }

    public void add(BudgetEntity budget, @Nullable RepositoryCallback<BudgetEntity> callback) {
        long now = now();
        budget.id = newId();
        budget.userId = LocalUser.ID;
        budget.groupId = null;
        budget.createdAt = now;
        budget.updatedAt = now;
        budget.isDeleted = false;
        runInBackground(() -> {
            validate(budget);
            dao.insert(budget);
            return budget;
        }, callback);
    }

    public void update(BudgetEntity budget, @Nullable RepositoryCallback<BudgetEntity> callback) {
        budget.updatedAt = now();
        runInBackground(() -> {
            BudgetEntity saved = requireActive(budget.id);
            budget.userId = saved.userId;
            budget.groupId = saved.groupId;
            budget.createdAt = saved.createdAt;
            budget.isDeleted = false;
            validate(budget);
            dao.update(budget);
            return budget;
        }, callback);
    }

    public void delete(String budgetId, @Nullable RepositoryCallback<Void> callback) {
        runInBackground(() -> {
            BudgetEntity saved = requireActive(budgetId);
            saved.isDeleted = true;
            saved.updatedAt = now();
            dao.update(saved);
            return null;
        }, callback);
    }

    private BudgetEntity requireActive(String budgetId) {
        BudgetEntity saved = dao.findById(budgetId);
        require(saved != null && !saved.isDeleted, ExpenseApp.text(R.string.err_budget_missing));
        return saved;
    }

    private void validate(BudgetEntity budget) {
        require(budget.limitAmount > 0, ExpenseApp.text(R.string.err_limit_positive));
        try {
            require(YearMonth.parse(budget.month).toString().equals(budget.month),
                    ExpenseApp.text(R.string.err_month_format));
        } catch (DateTimeParseException error) {
            throw new IllegalArgumentException(ExpenseApp.text(R.string.err_month_format), error);
        }
        if (budget.categoryId != null) {
            CategoryEntity category = db.categoryDao().findById(budget.categoryId);
            require(category != null && !category.isDeleted, ExpenseApp.text(R.string.err_category_missing));
            require(TransactionType.EXPENSE.equals(category.type), ExpenseApp.text(R.string.err_budget_expense_only));
        }
        require(dao.countDuplicates(budget.userId, budget.groupId, budget.categoryId,
                        budget.month, budget.id) == 0,
                ExpenseApp.text(R.string.err_budget_exists));
    }
}

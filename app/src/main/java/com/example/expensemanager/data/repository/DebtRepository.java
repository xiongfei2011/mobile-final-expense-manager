package com.example.expensemanager.data.repository;

import com.example.expensemanager.R;
import com.example.expensemanager.ExpenseApp;
import android.content.Context;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.data.local.DebtDao;
import com.example.expensemanager.data.local.DefaultCategories;
import com.example.expensemanager.data.model.DebtEntity;
import com.example.expensemanager.data.model.DebtPaymentEntity;
import com.example.expensemanager.data.model.DebtProgress;
import com.example.expensemanager.data.model.LocalUser;
import com.example.expensemanager.data.model.TransactionEntity;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.util.AppExecutors;
import com.example.expensemanager.util.CurrencyFormatter;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public class DebtRepository extends BaseRepository {
    private static volatile DebtRepository instance;

    private final DebtDao dao;

    public DebtRepository(AppDatabase db, AppExecutors executors) {
        super(db, executors);
        this.dao = db.debtDao();
    }

    public static DebtRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (DebtRepository.class) {
                if (instance == null) {
                    instance = new DebtRepository(AppDatabase.getInstance(context), AppExecutors.getInstance());
                }
            }
        }
        return instance;
    }

    public LiveData<List<DebtProgress>> observeAll() {
        return dao.observeProgress(LocalUser.ID);
    }

    public void getAll(RepositoryCallback<List<DebtProgress>> callback) {
        runInBackground(() -> dao.getProgress(LocalUser.ID), callback);
    }

    /** Newest first. */
    public void getPayments(String debtId, RepositoryCallback<List<DebtPaymentEntity>> callback) {
        runInBackground(() -> dao.getPayments(debtId), callback);
    }

    /** Adds the debt when its id is empty, otherwise edits it. */
    public void save(DebtEntity debt, @Nullable RepositoryCallback<DebtEntity> callback) {
        runInBackground(() -> {
            validate(debt);
            long now = now();
            if (debt.id.isEmpty()) {
                debt.id = newId();
                debt.userId = LocalUser.ID;
                debt.createdAt = now;
                debt.updatedAt = now;
                debt.isDeleted = false;
                dao.insert(debt);
                return debt;
            }
            DebtProgress saved = requireActive(debt.id);
            require(debt.amount >= saved.paid, ExpenseApp.text(R.string.err_debt_below_paid,
                    CurrencyFormatter.formatVND(saved.paid)));
            debt.userId = saved.debt.userId;
            debt.createdAt = saved.debt.createdAt;
            debt.updatedAt = now;
            debt.isDeleted = false;
            dao.update(debt);
            return debt;
        }, callback);
    }

    /** Deletes the debt with its payments and their interest transactions (docs/data-model.md 4.2). */
    public void delete(String debtId, @Nullable RepositoryCallback<Void> callback) {
        runInBackground(() -> {
            DebtEntity debt = requireActive(debtId).debt;
            long now = now();
            dao.softDeleteInterestTransactions(debtId, now);
            dao.softDeletePayments(debtId, now);
            debt.isDeleted = true;
            debt.updatedAt = now;
            dao.update(debt);
            return null;
        }, callback);
    }

    /**
     * Records a payment. Interest becomes an expense (BORROW) or income (LEND) transaction in the
     * same database transaction, so the payment and its transaction are saved together or not at all.
     */
    public void pay(String debtId, long principal, long interest, long paidDate,
                    @Nullable RepositoryCallback<DebtPaymentEntity> callback) {
        runInBackground(() -> {
            DebtProgress progress = requireActive(debtId);
            require(principal >= 0 && interest >= 0 && principal + interest > 0, ExpenseApp.text(R.string.err_payment_empty));
            require(principal <= progress.remaining(), ExpenseApp.text(R.string.err_payment_too_much,
                    CurrencyFormatter.formatVND(progress.remaining())));
            long now = now();
            DebtPaymentEntity payment = new DebtPaymentEntity();
            payment.id = newId();
            payment.debtId = debtId;
            payment.amount = principal;
            payment.interestAmount = interest;
            payment.paidDate = paidDate;
            payment.createdAt = now;
            payment.updatedAt = now;
            if (interest > 0) {
                boolean borrowed = DebtEntity.BORROW.equals(progress.debt.type);
                TransactionEntity transaction = new TransactionEntity();
                transaction.id = newId();
                transaction.userId = LocalUser.ID;
                transaction.type = borrowed ? TransactionType.EXPENSE : TransactionType.INCOME;
                transaction.categoryId = borrowed ? DefaultCategories.INTEREST_EXPENSE : DefaultCategories.INTEREST_INCOME;
                transaction.amount = interest;
                transaction.amountVnd = interest;
                transaction.note = progress.debt.personName;
                transaction.date = paidDate;
                transaction.createdAt = now;
                transaction.updatedAt = now;
                db.transactionDao().insert(transaction);
                payment.transactionId = transaction.id;
            }
            dao.insertPayment(payment);
            return payment;
        }, callback);
    }

    private DebtProgress requireActive(String debtId) {
        DebtProgress saved = dao.findProgress(debtId);
        require(saved != null && LocalUser.ID.equals(saved.debt.userId), ExpenseApp.text(R.string.err_debt_missing));
        return saved;
    }

    static void validate(DebtEntity debt) {
        require(DebtEntity.BORROW.equals(debt.type) || DebtEntity.LEND.equals(debt.type), ExpenseApp.text(R.string.err_debt_type));
        debt.personName = debt.personName.trim();
        require(!debt.personName.isEmpty() && debt.personName.length() <= 100, ExpenseApp.text(R.string.err_debt_person));
        require(debt.amount > 0, ExpenseApp.text(R.string.err_principal_positive));
        require(debt.interestRate >= 0 && debt.interestRate <= 100, ExpenseApp.text(R.string.err_interest_rate));
        require(debt.note == null || debt.note.length() <= 200, ExpenseApp.text(R.string.err_note_200));
        try {
            LocalDate start = LocalDate.parse(debt.startDate);
            require(debt.dueDate == null || !LocalDate.parse(debt.dueDate).isBefore(start),
                    ExpenseApp.text(R.string.err_due_before_start));
        } catch (DateTimeParseException badDate) {
            throw new IllegalArgumentException(ExpenseApp.text(R.string.err_date_invalid));
        }
    }
}

package com.example.expensemanager.data.repository;

import android.content.Context;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.data.local.DefaultCategories;
import com.example.expensemanager.data.local.ReminderDao;
import com.example.expensemanager.data.model.CategoryEntity;
import com.example.expensemanager.data.model.LocalUser;
import com.example.expensemanager.data.model.ReminderEntity;
import com.example.expensemanager.data.model.ReminderWithCategory;
import com.example.expensemanager.data.model.TransactionEntity;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.util.AppExecutors;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;

public class ReminderRepository extends BaseRepository {
    private static volatile ReminderRepository instance;

    private final ReminderDao dao;

    public ReminderRepository(AppDatabase db, AppExecutors executors) {
        super(db, executors);
        this.dao = db.reminderDao();
    }

    public static ReminderRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (ReminderRepository.class) {
                if (instance == null) {
                    instance = new ReminderRepository(AppDatabase.getInstance(context), AppExecutors.getInstance());
                }
            }
        }
        return instance;
    }

    public LiveData<List<ReminderWithCategory>> observeAll() {
        return dao.observeAll(LocalUser.ID);
    }

    public void getAll(RepositoryCallback<List<ReminderWithCategory>> callback) {
        runInBackground(() -> dao.getAll(LocalUser.ID), callback);
    }

    /** Adds the reminder when its id is empty, otherwise edits it. Editing turns a finished one back on. */
    public void save(ReminderEntity reminder, @Nullable RepositoryCallback<ReminderEntity> callback) {
        runInBackground(() -> {
            validate(reminder);
            long now = now();
            reminder.userId = LocalUser.ID;
            reminder.channel = ReminderEntity.CHANNEL_APP;
            reminder.isActive = true;
            reminder.isDeleted = false;
            reminder.updatedAt = now;
            if (reminder.id.isEmpty()) {
                reminder.id = newId();
                reminder.createdAt = now;
                dao.insert(reminder);
            } else {
                ReminderEntity saved = requireActive(reminder.id);
                reminder.createdAt = saved.createdAt;
                dao.update(reminder);
            }
            return reminder;
        }, callback);
    }

    /** Transactions already created from it stay (docs/data-model.md 4.2). */
    public void delete(String reminderId, @Nullable RepositoryCallback<Void> callback) {
        runInBackground(() -> {
            ReminderEntity reminder = requireActive(reminderId);
            reminder.isDeleted = true;
            reminder.updatedAt = now();
            dao.update(reminder);
            return null;
        }, callback);
    }

    /**
     * "Đã thanh toán": records the expense and moves the reminder to its next due date, or turns it
     * off when it does not repeat. Both are saved together or not at all.
     */
    public void markPaid(String reminderId, long amount, long paidDate,
                         @Nullable RepositoryCallback<TransactionEntity> callback) {
        runInBackground(() -> {
            ReminderEntity reminder = requireActive(reminderId);
            require(reminder.isActive, "Lời nhắc này đã thanh toán xong.");
            require(!ReminderEntity.DEBT.equals(reminder.type), "Khoản nợ được trả ở màn hình Khoản vay.");
            require(amount > 0, "Số tiền phải lớn hơn 0.");
            long now = now();
            TransactionEntity transaction = new TransactionEntity();
            transaction.id = newId();
            transaction.userId = LocalUser.ID;
            transaction.type = TransactionType.EXPENSE;
            transaction.categoryId = reminder.categoryId != null ? reminder.categoryId : DefaultCategories.OTHER_EXPENSE;
            transaction.amount = amount;
            transaction.amountVnd = amount;
            transaction.note = reminder.title;
            transaction.date = paidDate;
            transaction.createdAt = now;
            transaction.updatedAt = now;
            db.transactionDao().insert(transaction);

            String next = reminder.nextDueDate();
            if (next == null) {
                reminder.isActive = false;
            } else {
                reminder.dueDate = next;
            }
            reminder.updatedAt = now;
            dao.update(reminder);
            return transaction;
        }, callback);
    }

    private ReminderEntity requireActive(String reminderId) {
        ReminderEntity saved = dao.findById(reminderId);
        require(saved != null && LocalUser.ID.equals(saved.userId), "Lời nhắc không tồn tại.");
        return saved;
    }

    private void validate(ReminderEntity reminder) {
        reminder.title = reminder.title.trim();
        require(!reminder.title.isEmpty() && reminder.title.length() <= 100, "Nhập tên khoản cần thanh toán.");
        require(Arrays.asList(ReminderEntity.BILL, ReminderEntity.CREDIT_CARD, ReminderEntity.INSTALLMENT)
                .contains(reminder.type), "Loại nhắc không hợp lệ.");
        require(reminder.amount == null || reminder.amount > 0, "Số tiền phải lớn hơn 0.");
        require(Arrays.asList(ReminderEntity.REPEAT_NONE, ReminderEntity.REPEAT_MONTHLY, ReminderEntity.REPEAT_YEARLY)
                .contains(reminder.repeat), "Chu kỳ lặp không hợp lệ.");
        reminder.debtId = null;
        if (reminder.categoryId != null) {
            CategoryEntity category = db.categoryDao().findById(reminder.categoryId);
            require(category != null && !category.isDeleted && TransactionType.EXPENSE.equals(category.type),
                    "Danh mục không hợp lệ.");
        }
        try {
            LocalDate.parse(reminder.dueDate);
        } catch (DateTimeParseException badDate) {
            throw new IllegalArgumentException("Ngày đến hạn không hợp lệ.");
        }
    }
}

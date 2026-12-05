package com.example.expensemanager.data.repository;

import android.content.Context;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.data.local.TransactionDao;
import com.example.expensemanager.data.model.CategoryEntity;
import com.example.expensemanager.data.model.LocalUser;
import com.example.expensemanager.data.model.TagEntity;
import com.example.expensemanager.data.model.TransactionEntity;
import com.example.expensemanager.data.model.TransactionTagEntity;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.data.model.TransactionWithDetails;
import com.example.expensemanager.util.AppExecutors;
import com.example.expensemanager.util.DateRanges;
import com.example.expensemanager.util.MoneyUtils;

import java.time.YearMonth;
import java.util.Collections;
import java.util.List;

public class TransactionRepository extends BaseRepository {
    private static volatile TransactionRepository instance;

    private final TransactionDao dao;

    public TransactionRepository(AppDatabase db, AppExecutors executors) {
        super(db, executors);
        this.dao = db.transactionDao();
    }

    public static TransactionRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (TransactionRepository.class) {
                if (instance == null) {
                    instance = new TransactionRepository(
                            AppDatabase.getInstance(context), AppExecutors.getInstance());
                }
            }
        }
        return instance;
    }

    public LiveData<List<TransactionEntity>> observeMonth(YearMonth month) {
        DateRanges.Range range = DateRanges.month(month);
        return dao.observeVisibleInRange(LocalUser.ID, range.from, range.to);
    }

    public LiveData<Long> observeMonthTotal(String type, YearMonth month) {
        DateRanges.Range range = DateRanges.month(month);
        return dao.observeTotal(LocalUser.ID, type, range.from, range.to);
    }

    /** Every visible transaction with its category and tags; a null tag means no filter. */
    public LiveData<List<TransactionWithDetails>> observeWithDetails(@Nullable String tagId) {
        return tagId == null
                ? dao.observeVisibleWithDetails(LocalUser.ID)
                : dao.observeVisibleWithDetailsByTag(LocalUser.ID, tagId);
    }

    /** Every transaction not deleted, hidden ones too. */
    public LiveData<List<TransactionWithDetails>> observeAllWithDetails() {
        return dao.observeAllWithDetails(LocalUser.ID);
    }

    /** Hides a transaction from the lists or shows it again; totals and reports still count it. */
    public void setHidden(String transactionId, boolean hidden, @Nullable RepositoryCallback<Void> callback) {
        runInBackground(() -> {
            TransactionEntity saved = requireActive(transactionId);
            saved.isHidden = hidden;
            saved.updatedAt = now(); // so the change syncs
            dao.update(saved);
            return null;
        }, callback);
    }

    public void add(TransactionEntity transaction, @Nullable RepositoryCallback<TransactionEntity> callback) {
        add(transaction, Collections.emptyList(), callback);
    }

    /** Saves the transaction and its tags together: either all of it is saved or none. */
    public void add(TransactionEntity transaction, List<String> tagIds,
                    @Nullable RepositoryCallback<TransactionEntity> callback) {
        long now = now();
        transaction.id = newId();
        transaction.userId = LocalUser.ID;
        transaction.createdAt = now;
        transaction.updatedAt = now;
        transaction.isDeleted = false;
        fillVndAmount(transaction);
        runInBackground(() -> {
            validate(transaction);
            dao.insert(transaction);
            attachTags(transaction.id, tagIds);
            return transaction;
        }, callback);
    }

    public void update(TransactionEntity transaction, @Nullable RepositoryCallback<TransactionEntity> callback) {
        update(transaction, null, callback);
    }

    /** Saves the edit and, when {@code tagIds} is not null, replaces the tags in the same SQLite transaction. */
    public void update(TransactionEntity transaction, @Nullable List<String> tagIds,
                       @Nullable RepositoryCallback<TransactionEntity> callback) {
        transaction.updatedAt = now();
        fillVndAmount(transaction);
        runInBackground(() -> {
            TransactionEntity saved = requireActive(transaction.id);
            transaction.userId = saved.userId;
            transaction.createdAt = saved.createdAt;
            transaction.isDeleted = false;
            validate(transaction);
            dao.update(transaction);
            if (tagIds != null) {
                db.tagDao().detachAllFromTransaction(transaction.id);
                attachTags(transaction.id, tagIds);
            }
            return transaction;
        }, callback);
    }

    private void attachTags(String transactionId, List<String> tagIds) {
        for (String tagId : tagIds) {
            TagEntity tag = db.tagDao().findById(tagId);
            require(tag != null && !tag.isDeleted && LocalUser.ID.equals(tag.userId),
                    "Thẻ không tồn tại.");
            db.tagDao().attach(new TransactionTagEntity(transactionId, tagId));
        }
    }

    public void delete(String transactionId, @Nullable RepositoryCallback<Void> callback) {
        runInBackground(() -> {
            TransactionEntity saved = requireActive(transactionId);
            saved.isDeleted = true;
            saved.updatedAt = now();
            dao.update(saved);
            db.tagDao().detachAllFromTransaction(transactionId);
            return null;
        }, callback);
    }

    private TransactionEntity requireActive(String transactionId) {
        TransactionEntity saved = dao.findById(transactionId);
        require(saved != null && !saved.isDeleted, "Giao dịch không tồn tại.");
        return saved;
    }

    private static void fillVndAmount(TransactionEntity transaction) {
        if (MoneyUtils.VND.equals(transaction.currency)) {
            transaction.amountVnd = transaction.amount;
        }
    }

    private void validate(TransactionEntity transaction) {
        require(TransactionType.isValid(transaction.type), "Loại giao dịch không hợp lệ.");
        require(transaction.amount > 0, "Số tiền phải lớn hơn 0.");
        require(transaction.amountVnd > 0, "Chưa quy đổi số tiền sang VND.");
        require(transaction.currency.matches("[A-Z]{3}"), "Mã tiền tệ không hợp lệ.");
        require(transaction.date > 0, "Chưa chọn ngày giao dịch.");
        require(transaction.note == null || transaction.note.length() <= 200,
                "Mô tả tối đa 200 ký tự.");
        CategoryEntity category = db.categoryDao().findById(transaction.categoryId);
        require(category != null && !category.isDeleted
                        && (category.isDefault() || LocalUser.ID.equals(category.userId)),
                "Danh mục không tồn tại.");
        require(category.type.equals(transaction.type), "Danh mục không đúng loại thu/chi.");
    }
}

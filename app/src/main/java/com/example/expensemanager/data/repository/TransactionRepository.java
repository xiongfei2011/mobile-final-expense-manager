package com.example.expensemanager.data.repository;

import android.app.Application;
import androidx.lifecycle.LiveData;
import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.data.local.dao.TagDao;
import com.example.expensemanager.data.local.dao.TransactionDao;
import com.example.expensemanager.data.local.entity.Transaction;
import com.example.expensemanager.data.local.entity.TransactionTagCrossRef;
import com.example.expensemanager.data.local.entity.TransactionWithDetails;
import java.util.List;

public class TransactionRepository {
    private final AppDatabase database;
    private final TransactionDao transactionDao;
    private final TagDao tagDao;

    public TransactionRepository(Application application) {
        this.database = AppDatabase.getDatabase(application);
        this.transactionDao = database.transactionDao();
        this.tagDao = database.tagDao();
    }

    public LiveData<List<TransactionWithDetails>> getAllTransactions() {
        return transactionDao.getAllTransactionsWithDetails();
    }

    public LiveData<TransactionWithDetails> getTransactionById(long id) {
        return transactionDao.getTransactionById(id);
    }

    public LiveData<List<TransactionWithDetails>> getTransactionsByTag(long tagId) {
        return transactionDao.getTransactionsByTag(tagId);
    }

    public void insertTransactionWithTags(Transaction transaction, List<Long> tagIds, Runnable onComplete) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            database.runInTransaction(() -> {
                long transactionId = transactionDao.insertTransaction(transaction);
                attachTags(transactionId, tagIds);
            });
            if (onComplete != null) {
                onComplete.run();
            }
        });
    }

    public void updateTransactionWithTags(Transaction transaction, List<Long> tagIds, Runnable onComplete) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            database.runInTransaction(() -> {
                transactionDao.updateTransaction(transaction);
                tagDao.clearTagsForTransaction(transaction.id);
                attachTags(transaction.id, tagIds);
            });
            if (onComplete != null) {
                onComplete.run();
            }
        });
    }

    public void deleteTransaction(long transactionId, Runnable onComplete) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            transactionDao.deleteTransactionById(transactionId);
            if (onComplete != null) {
                onComplete.run();
            }
        });
    }

    private void attachTags(long transactionId, List<Long> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return;
        }
        for (Long tagId : tagIds) {
            if (tagId != null) {
                tagDao.attachTagToTransaction(new TransactionTagCrossRef(transactionId, tagId));
            }
        }
    }
}
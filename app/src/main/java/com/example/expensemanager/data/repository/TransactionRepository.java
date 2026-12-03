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
    private final TransactionDao transactionDao;
    private final TagDao tagDao;

    public TransactionRepository(Application application) {
        AppDatabase db = AppDatabase.getDatabase(application);
        this.transactionDao = db.transactionDao();
        this.tagDao = db.tagDao();
    }

    public LiveData<List<TransactionWithDetails>> getAllTransactions() {
        return transactionDao.getAllTransactionsWithDetails();
    }

    public LiveData<List<TransactionWithDetails>> getTransactionsByTag(long tagId) {
        return transactionDao.getTransactionsByTag(tagId);
    }

    public void insertTransactionWithTags(Transaction transaction, List<Long> tagIds, Runnable onComplete) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            long transactionId = transactionDao.insertTransaction(transaction);
            if (tagIds != null && !tagIds.isEmpty()) {
                for (Long tagId : tagIds) {
                    tagDao.attachTagToTransaction(new TransactionTagCrossRef(transactionId, tagId));
                }
            }
            if (onComplete != null) {
                onComplete.run();
            }
        });
    }
}
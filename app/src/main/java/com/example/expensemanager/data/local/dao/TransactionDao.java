package com.example.expensemanager.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Update;
import com.example.expensemanager.data.local.entity.TransactionWithDetails;
import java.util.List;

@Dao
public interface TransactionDao {
    @Transaction
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC, id DESC")
    LiveData<List<TransactionWithDetails>> getAllTransactionsWithDetails();

    @Transaction
    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    LiveData<TransactionWithDetails> getTransactionById(long id);

    @Transaction
    @Query("SELECT t.* FROM transactions t " +
            "INNER JOIN transaction_tag_cross_ref ref ON t.id = ref.transactionId " +
            "WHERE ref.tagId = :tagId ORDER BY t.timestamp DESC, t.id DESC")
    LiveData<List<TransactionWithDetails>> getTransactionsByTag(long tagId);

    @Insert
    long insertTransaction(com.example.expensemanager.data.local.entity.Transaction transaction);

    @Update
    int updateTransaction(com.example.expensemanager.data.local.entity.Transaction transaction);

    @Query("DELETE FROM transactions WHERE id = :transactionId")
    int deleteTransactionById(long transactionId);
}
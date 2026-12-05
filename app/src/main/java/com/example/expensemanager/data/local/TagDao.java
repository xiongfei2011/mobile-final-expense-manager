package com.example.expensemanager.data.local;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.expensemanager.data.model.TagEntity;
import com.example.expensemanager.data.model.TransactionTagEntity;

import java.util.List;

@Dao
public interface TagDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insert(TagEntity tag);

    @Update
    void update(TagEntity tag);

    @Nullable
    @Query("SELECT * FROM tags WHERE id = :id")
    TagEntity findById(String id);

    @Query("SELECT * FROM tags WHERE userId = :userId AND isDeleted = 0 ORDER BY name COLLATE NOCASE")
    LiveData<List<TagEntity>> observeAll(String userId);

    @Query("SELECT * FROM tags WHERE userId = :userId AND isDeleted = 0")
    List<TagEntity> getAll(String userId);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void attach(TransactionTagEntity link);

    /** transaction_tags has no updatedAt; the transaction's tells the sync that its tags changed. */
    @Query("UPDATE transactions SET updatedAt = :now WHERE id = :transactionId")
    void touchTransaction(String transactionId, long now);

    @Query("DELETE FROM transaction_tags WHERE transactionId = :transactionId AND tagId = :tagId")
    void detach(String transactionId, String tagId);

    @Query("DELETE FROM transaction_tags WHERE transactionId = :transactionId")
    void detachAllFromTransaction(String transactionId);

    @Query("DELETE FROM transaction_tags WHERE tagId = :tagId")
    void detachFromAllTransactions(String tagId);
}

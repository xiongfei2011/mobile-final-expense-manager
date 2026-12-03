package com.example.expensemanager.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import com.example.expensemanager.data.local.entity.Tag;
import com.example.expensemanager.data.local.entity.TransactionTagCrossRef;
import java.util.List;

@Dao
public interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name ASC")
    LiveData<List<Tag>> getAllTags();

    @Query("SELECT COUNT(*) FROM tags WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name))")
    int countDuplicateTag(String name);

    @Insert
    long insertTag(Tag tag);

    @Delete
    void deleteTag(Tag tag);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void attachTagToTransaction(TransactionTagCrossRef crossRef);

    @Query("DELETE FROM transaction_tag_cross_ref WHERE transactionId = :transactionId AND tagId = :tagId")
    void detachTagFromTransaction(long transactionId, long tagId);

    @Query("DELETE FROM transaction_tag_cross_ref WHERE transactionId = :transactionId")
    void clearTagsForTransaction(long transactionId);
}
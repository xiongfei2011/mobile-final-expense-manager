package com.example.expensemanager.data.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;

/** Links a transaction to a tag. Has no common fields (docs/data-model.md, section 3.3). */
@Entity(
        tableName = "transaction_tags",
        primaryKeys = {"transactionId", "tagId"},
        foreignKeys = {
                @ForeignKey(entity = TransactionEntity.class, parentColumns = "id",
                        childColumns = "transactionId", onDelete = ForeignKey.CASCADE),
                @ForeignKey(entity = TagEntity.class, parentColumns = "id",
                        childColumns = "tagId", onDelete = ForeignKey.CASCADE)},
        indices = {@Index("tagId")})
public class TransactionTagEntity {
    @NonNull
    public String transactionId;

    @NonNull
    public String tagId;

    public TransactionTagEntity(@NonNull String transactionId, @NonNull String tagId) {
        this.transactionId = transactionId;
        this.tagId = tagId;
    }
}

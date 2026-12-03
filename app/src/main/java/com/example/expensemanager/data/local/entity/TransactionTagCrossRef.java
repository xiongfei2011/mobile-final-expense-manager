package com.example.expensemanager.data.local.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;

@Entity(
        tableName = "transaction_tag_cross_ref",
        primaryKeys = {"transactionId", "tagId"},
        foreignKeys = {
                @ForeignKey(
                        entity = Transaction.class,
                        parentColumns = "id",
                        childColumns = "transactionId",
                        onDelete = ForeignKey.CASCADE
                ),
                @ForeignKey(
                        entity = Tag.class,
                        parentColumns = "id",
                        childColumns = "tagId",
                        onDelete = ForeignKey.CASCADE
                )
        },
        indices = {@Index("tagId")}
)
public class TransactionTagCrossRef {
    public long transactionId;
    public long tagId;

    public TransactionTagCrossRef(long transactionId, long tagId) {
        this.transactionId = transactionId;
        this.tagId = tagId;
    }
}
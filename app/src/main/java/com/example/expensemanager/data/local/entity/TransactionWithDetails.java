package com.example.expensemanager.data.local.entity;

import androidx.room.Embedded;
import androidx.room.Junction;
import androidx.room.Relation;
import java.util.List;

public class TransactionWithDetails {
    @Embedded
    public Transaction transaction;

    @Relation(
            parentColumn = "categoryId",
            entityColumn = "id"
    )
    public Category category;

    @Relation(
            parentColumn = "id",
            entityColumn = "id",
            associateBy = @Junction(
                    value = TransactionTagCrossRef.class,
                    parentColumn = "transactionId",
                    entityColumn = "tagId"
            )
    )
    public List<Tag> tags;
}
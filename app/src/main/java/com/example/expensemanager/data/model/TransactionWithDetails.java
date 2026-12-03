package com.example.expensemanager.data.model;

import androidx.room.Embedded;
import androidx.room.Junction;
import androidx.room.Relation;

import java.util.List;

/** A transaction with its category and tags, for lists. */
public class TransactionWithDetails {
    @Embedded
    public TransactionEntity transaction;

    @Relation(parentColumn = "categoryId", entityColumn = "id")
    public CategoryEntity category;

    @Relation(parentColumn = "id", entityColumn = "id",
            associateBy = @Junction(value = TransactionTagEntity.class,
                    parentColumn = "transactionId", entityColumn = "tagId"))
    public List<TagEntity> tags;
}

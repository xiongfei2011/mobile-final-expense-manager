package com.example.expensemanager.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "transactions",
        foreignKeys = @ForeignKey(
                entity = Category.class,
                parentColumns = "id",
                childColumns = "categoryId",
                onDelete = ForeignKey.RESTRICT
        ),
        indices = {@Index("categoryId")}
)
public class Transaction {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public double amount;
    public String note;
    public long timestamp;
    public long categoryId;

    @NonNull
    public String type;

    public Transaction(double amount, String note, long timestamp, long categoryId, @NonNull String type) {
        this.amount = amount;
        this.note = note;
        this.timestamp = timestamp;
        this.categoryId = categoryId;
        this.type = type;
    }
}
package com.example.expensemanager.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "categories", indices = {@Index("userId")})
public class CategoryEntity {
    @PrimaryKey
    @NonNull
    public String id = "";

    @Nullable
    public String userId;

    @NonNull
    public String name = "";

    @NonNull
    public String type = TransactionType.EXPENSE;

    @NonNull
    public String icon = "";

    @NonNull
    public String color = "";

    public long createdAt;
    public long updatedAt;
    public boolean isDeleted;

    public boolean isDefault() {
        return userId == null;
    }
}

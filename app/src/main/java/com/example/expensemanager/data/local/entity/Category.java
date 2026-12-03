package com.example.expensemanager.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "categories",
        indices = {@Index(value = {"name", "type"}, unique = true)}
)
public class Category {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String name;

    @NonNull
    public String type; // "INCOME" hoặc "EXPENSE"

    public boolean isDefault;

    public Category(@NonNull String name, @NonNull String type, boolean isDefault) {
        this.name = name;
        this.type = type;
        this.isDefault = isDefault;
    }
}
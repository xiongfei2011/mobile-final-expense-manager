package com.example.expensemanager.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "tags",
        indices = {@Index(value = {"name"}, unique = true)}
)
public class Tag {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String name;

    public Tag(@NonNull String name) {
        this.name = name;
    }
}
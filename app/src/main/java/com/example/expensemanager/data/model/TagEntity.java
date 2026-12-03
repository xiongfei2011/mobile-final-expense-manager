package com.example.expensemanager.data.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "tags", indices = {@Index("userId")})
public class TagEntity {
    @PrimaryKey
    @NonNull
    public String id = "";

    @NonNull
    public String userId = "";

    @NonNull
    public String name = "";

    public long createdAt;
    public long updatedAt;
    public boolean isDeleted;
}

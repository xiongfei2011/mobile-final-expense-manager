package com.example.expensemanager.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "debts", indices = @Index("userId"))
public class DebtEntity {
    public static final String BORROW = "BORROW";
    public static final String LEND = "LEND";

    @PrimaryKey
    @NonNull
    public String id = "";

    @NonNull
    public String userId = "";

    @NonNull
    public String type = BORROW;

    @NonNull
    public String personName = "";

    public long amount;

    public double interestRate;

    @NonNull
    public String startDate = "";

    @Nullable
    public String dueDate;

    @Nullable
    public String note;

    public long createdAt;
    public long updatedAt;
    public boolean isDeleted;
}

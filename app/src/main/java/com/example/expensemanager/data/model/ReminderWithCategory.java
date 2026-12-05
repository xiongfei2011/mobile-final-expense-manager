package com.example.expensemanager.data.model;

import androidx.annotation.Nullable;
import androidx.room.Embedded;

public class ReminderWithCategory {
    @Embedded
    public ReminderEntity reminder;

    @Nullable
    public String categoryName;
}

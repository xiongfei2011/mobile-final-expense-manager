package com.example.expensemanager.data.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "exchange_rates")
public class ExchangeRateEntity {
    @PrimaryKey
    @NonNull
    public String currency = "";

    @NonNull
    public String rateToVnd = "";

    public long updatedAt;
}

package com.example.expensemanager.data.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Latest known exchange rate to VND for a foreign currency (docs/data-model.md, section 3.5).
 * Stored locally so offline conversion and display keep working.
 */
@Entity(tableName = "exchange_rates")
public class ExchangeRateEntity {
    @PrimaryKey
    @NonNull
    public String currency = "";

    /** How many VND one whole unit of {@link #currency} equals, stored as text for BigDecimal. */
    @NonNull
    public String rateToVnd = "";

    public long updatedAt;
}

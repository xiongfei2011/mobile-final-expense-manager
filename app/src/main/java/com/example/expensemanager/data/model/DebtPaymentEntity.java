package com.example.expensemanager.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "debt_payments",
        foreignKeys = @ForeignKey(
                entity = DebtEntity.class,
                parentColumns = "id",
                childColumns = "debtId",
                onDelete = ForeignKey.RESTRICT),
        indices = @Index("debtId"))
public class DebtPaymentEntity {
    @PrimaryKey
    @NonNull
    public String id = "";

    @NonNull
    public String debtId = "";

    /** Principal paid back this time, >= 0. */
    public long amount;

    /** Interest paid this time, >= 0; amount + interestAmount > 0. */
    public long interestAmount;

    public long paidDate;

    /** The interest transaction the app created, when interestAmount > 0. */
    @Nullable
    public String transactionId;

    public long createdAt;
    public long updatedAt;
    public boolean isDeleted;
}

package com.example.expensemanager.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Table {@code transactions} (docs/data-model.md, section 3.4).
 * Named TransactionEntity so it does not clash with Room's {@code @Transaction} annotation.
 */
@Entity(
        tableName = "transactions",
        foreignKeys = @ForeignKey(
                entity = CategoryEntity.class,
                parentColumns = "id",
                childColumns = "categoryId",
                onDelete = ForeignKey.RESTRICT),
        indices = {@Index({"userId", "date"}), @Index("categoryId")})
public class TransactionEntity {
    @PrimaryKey
    @NonNull
    public String id = "";

    @NonNull
    public String userId = "";

    @NonNull
    public String categoryId = "";

    @NonNull
    public String type = TransactionType.EXPENSE;

    public long amount;

    @NonNull
    public String currency = "VND";

    public long amountVnd;

    @Nullable
    public String note;

    public long date;

    public boolean isHidden;

    public long createdAt;
    public long updatedAt;
    public boolean isDeleted;
}

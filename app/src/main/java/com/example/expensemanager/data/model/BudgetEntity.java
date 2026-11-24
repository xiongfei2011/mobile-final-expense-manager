package com.example.expensemanager.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Table {@code budgets} (docs/data-model.md, section 3.6). */
@Entity(
        tableName = "budgets",
        foreignKeys = @ForeignKey(
                entity = CategoryEntity.class,
                parentColumns = "id",
                childColumns = "categoryId",
                onDelete = ForeignKey.RESTRICT),
        indices = {@Index({"userId", "month"}), @Index({"groupId", "month"}), @Index("categoryId")})
public class BudgetEntity {
    @PrimaryKey
    @NonNull
    public String id = "";

    /** Exactly one of {@link #userId} (personal budget) and {@link #groupId} (group budget) is set. */
    @Nullable
    public String userId;

    @Nullable
    public String groupId;

    /** An EXPENSE category, or {@code null} for a budget over every expense. */
    @Nullable
    public String categoryId;

    /** Limit in VND. Always > 0. */
    public long limitAmount;

    /** Month in {@code yyyy-MM} form, for example {@code 2026-11}. */
    @NonNull
    public String month = "";

    public long createdAt;
    public long updatedAt;
    public boolean isDeleted;
}

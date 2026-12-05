package com.example.expensemanager.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Money borrowed or lent. The principal is never income or expense; only interest is (docs/data-model.md 7.1). */
@Entity(tableName = "debts", indices = @Index("userId"))
public class DebtEntity {
    /** The user borrowed the money and pays it back. */
    public static final String BORROW = "BORROW";
    /** The user lent the money and is paid back. */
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

    /** Principal in VND, > 0. */
    public long amount;

    /** Percent per year, only used to suggest the interest of a payment. */
    public double interestRate;

    /** "yyyy-MM-dd". */
    @NonNull
    public String startDate = "";

    /** "yyyy-MM-dd", not before startDate. */
    @Nullable
    public String dueDate;

    @Nullable
    public String note;

    public long createdAt;
    public long updatedAt;
    public boolean isDeleted;
}

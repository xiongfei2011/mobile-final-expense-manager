package com.example.expensemanager.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import java.time.LocalDate;

/** A bill to remember (docs/data-model.md 3.9). Only a reminder: nothing counts as spent until it is marked paid. */
@Entity(
        tableName = "reminders",
        foreignKeys = {
                @ForeignKey(entity = CategoryEntity.class, parentColumns = "id", childColumns = "categoryId",
                        onDelete = ForeignKey.RESTRICT),
                @ForeignKey(entity = DebtEntity.class, parentColumns = "id", childColumns = "debtId",
                        onDelete = ForeignKey.RESTRICT)},
        indices = {@Index({"userId", "dueDate"}), @Index("categoryId"), @Index("debtId")})
public class ReminderEntity {
    public static final String BILL = "BILL";
    public static final String CREDIT_CARD = "CREDIT_CARD";
    public static final String INSTALLMENT = "INSTALLMENT";
    /** Kept for the data model; debts already remind from their own due date, so the app offers no form for it. */
    public static final String DEBT = "DEBT";

    public static final String REPEAT_NONE = "NONE";
    public static final String REPEAT_MONTHLY = "MONTHLY";
    public static final String REPEAT_YEARLY = "YEARLY";

    /** Email and SMS need an account with an address; only in-app notifications exist so far. */
    public static final String CHANNEL_APP = "APP";

    @PrimaryKey
    @NonNull
    public String id = "";

    @NonNull
    public String userId = "";

    @NonNull
    public String title = "";

    @NonNull
    public String type = BILL;

    /** Expected amount in VND; the real one is asked when it is paid. */
    @Nullable
    public Long amount;

    /** Category of the expense created when it is paid; "Khác" when empty. */
    @Nullable
    public String categoryId;

    @Nullable
    public String debtId;

    /** Next due date, "yyyy-MM-dd". */
    @NonNull
    public String dueDate = "";

    @NonNull
    public String repeat = REPEAT_MONTHLY;

    @NonNull
    public String channel = CHANNEL_APP;

    public boolean isActive = true;

    public long createdAt;
    public long updatedAt;
    public boolean isDeleted;

    /** The due date after this one is paid, or null when it does not repeat (docs/data-model.md 6.3). */
    @Nullable
    public String nextDueDate() {
        LocalDate due = LocalDate.parse(dueDate);
        return REPEAT_MONTHLY.equals(repeat) ? due.plusMonths(1).toString()
                : REPEAT_YEARLY.equals(repeat) ? due.plusYears(1).toString() : null;
    }

    /** Active and due within the given days, or already late. */
    public boolean isDueWithin(LocalDate today, int days) {
        return isActive && !LocalDate.parse(dueDate).isAfter(today.plusDays(days));
    }
}

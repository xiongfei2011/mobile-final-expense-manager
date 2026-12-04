package com.example.expensemanager.data.model;

import androidx.annotation.Nullable;
import androidx.room.Embedded;

import com.example.expensemanager.util.DateRanges;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** A debt with what has been paid back so far; the status is worked out, never stored. */
public class DebtProgress {
    @Embedded
    public DebtEntity debt;

    /** Principal paid back. */
    public long paid;

    @Nullable
    public Long lastPaidDate;

    public long remaining() {
        return debt.amount - paid;
    }

    public boolean isDone() {
        return remaining() <= 0;
    }

    public boolean isOverdue(LocalDate today) {
        return !isDone() && debt.dueDate != null && LocalDate.parse(debt.dueDate).isBefore(today);
    }

    /** Not paid off and due within the given days, or already overdue. */
    public boolean isDueWithin(LocalDate today, int days) {
        return !isDone() && debt.dueDate != null && !LocalDate.parse(debt.dueDate).isAfter(today.plusDays(days));
    }

    /** Simple interest on what is left since the last payment, or since the start (docs/data-model.md 7.3). */
    public long suggestedInterest(LocalDate on) {
        LocalDate from = lastPaidDate != null
                ? Instant.ofEpochMilli(lastPaidDate).atZone(DateRanges.ZONE).toLocalDate()
                : LocalDate.parse(debt.startDate);
        long days = Math.max(0, ChronoUnit.DAYS.between(from, on));
        return Math.round(Math.max(0, remaining()) * debt.interestRate / 100 * days / 365);
    }
}

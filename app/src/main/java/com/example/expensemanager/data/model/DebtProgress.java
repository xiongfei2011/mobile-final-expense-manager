package com.example.expensemanager.data.model;

import androidx.annotation.Nullable;
import androidx.room.Embedded;

import com.example.expensemanager.util.DateRanges;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class DebtProgress {
    @Embedded
    public DebtEntity debt;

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

    public boolean isDueWithin(LocalDate today, int days) {
        return !isDone() && debt.dueDate != null && !LocalDate.parse(debt.dueDate).isAfter(today.plusDays(days));
    }

    public long suggestedInterest(LocalDate on) {
        LocalDate from = lastPaidDate != null
                ? Instant.ofEpochMilli(lastPaidDate).atZone(DateRanges.ZONE).toLocalDate()
                : LocalDate.parse(debt.startDate);
        long days = Math.max(0, ChronoUnit.DAYS.between(from, on));
        return Math.round(Math.max(0, remaining()) * debt.interestRate / 100 * days / 365);
    }
}

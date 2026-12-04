package com.example.expensemanager.data.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.Instant;
import java.time.LocalDate;

public class DebtProgressTest {
    private static final LocalDate NOV_25 = LocalDate.of(2026, 11, 25);

    @Test
    public void interestIsSimpleInterestOnWhatIsLeftSinceStart() {
        // docs/data-model.md section 8, event 9: 5.000.000 × 12% × 15/365 = 24.657,53.
        DebtProgress progress = debt(5_000_000, 12, "2026-11-10", "2026-12-10", 0, null);
        assertEquals(24_658, progress.suggestedInterest(NOV_25));
    }

    @Test
    public void interestCountsFromTheLastPaymentInVietnamTime() {
        // 23:30 on 20 Nov in Vietnam; 3.000.000 left × 12% × 5/365 = 4.931,5.
        long nov20Late = Instant.parse("2026-11-20T16:30:00Z").toEpochMilli();
        DebtProgress progress = debt(5_000_000, 12, "2026-11-10", null, 2_000_000, nov20Late);
        assertEquals(4_932, progress.suggestedInterest(NOV_25));
        assertEquals(0, debt(1_000_000, 0, "2026-11-10", null, 0, null).suggestedInterest(NOV_25));
    }

    @Test
    public void statusComesFromWhatIsLeftAndTheDueDate() {
        DebtProgress late = debt(1_000_000, 0, "2026-11-01", "2026-11-24", 400_000, null);
        assertEquals(600_000, late.remaining());
        assertTrue(late.isOverdue(NOV_25));
        assertTrue(late.isDueWithin(NOV_25, 3));

        DebtProgress soon = debt(1_000_000, 0, "2026-11-01", "2026-11-28", 0, null);
        assertFalse(soon.isOverdue(NOV_25));
        assertTrue(soon.isDueWithin(NOV_25, 3));
        assertFalse(soon.isDueWithin(NOV_25, 2));

        DebtProgress paidOff = debt(1_000_000, 0, "2026-11-01", "2026-11-24", 1_000_000, null);
        assertTrue(paidOff.isDone());
        assertFalse("A paid-off debt is never late", paidOff.isOverdue(NOV_25));
        assertFalse(debt(1_000_000, 0, "2026-11-01", null, 0, null).isDueWithin(NOV_25, 3));
    }

    private static DebtProgress debt(long amount, double rate, String start, String due, long paid, Long lastPaid) {
        DebtProgress progress = new DebtProgress();
        progress.debt = new DebtEntity();
        progress.debt.amount = amount;
        progress.debt.interestRate = rate;
        progress.debt.startDate = start;
        progress.debt.dueDate = due;
        progress.paid = paid;
        progress.lastPaidDate = lastPaid;
        return progress;
    }
}

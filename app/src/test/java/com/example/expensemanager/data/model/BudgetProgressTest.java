package com.example.expensemanager.data.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;

/** Alerts fire once when spending passes 80% and once when it passes 100% of the limit. */
public class BudgetProgressTest {
    private static final long LIMIT = 1_000_000;

    @Test
    public void passingEightyPercentAlerts() {
        assertTrue(BudgetProgress.crossesAlert(0, 850_000, LIMIT));
        assertTrue(BudgetProgress.crossesAlert(799_999, 800_000, LIMIT));
    }

    @Test
    public void passingTheLimitAlerts() {
        assertTrue(BudgetProgress.crossesAlert(850_000, 1_050_000, LIMIT));
        assertTrue(BudgetProgress.crossesAlert(999_999, 1_000_000, LIMIT));
    }

    @Test
    public void stayingInsideABandDoesNotAlertAgain() {
        assertFalse(BudgetProgress.crossesAlert(0, 799_999, LIMIT));
        assertFalse(BudgetProgress.crossesAlert(800_000, 900_000, LIMIT));
        assertFalse(BudgetProgress.crossesAlert(1_000_000, 2_000_000, LIMIT));
    }

    @Test
    public void percentAndRemaining() {
        BudgetProgress progress = new BudgetProgress();
        progress.budget = new BudgetEntity();
        progress.budget.limitAmount = LIMIT;
        progress.spent = 1_050_000;
        assertEquals(105, progress.percent());
        assertEquals(-50_000, progress.remaining());
    }

    @Test
    public void dailyAllowanceSplitsWhatIsLeftOverTheRemainingDays() {
        BudgetProgress progress = new BudgetProgress();
        progress.budget = new BudgetEntity();
        progress.budget.limitAmount = LIMIT;
        progress.budget.month = "2026-11";
        progress.spent = 400_000;
        // 21 to 30 November is 10 days, today included.
        assertEquals(60_000, progress.dailyAllowance(LocalDate.of(2026, 11, 21)));
        assertEquals(600_000, progress.dailyAllowance(LocalDate.of(2026, 11, 30)));
        assertEquals(-1, progress.dailyAllowance(LocalDate.of(2026, 12, 1)));
        progress.spent = 1_200_000;
        assertEquals(0, progress.dailyAllowance(LocalDate.of(2026, 11, 21)));
    }
}

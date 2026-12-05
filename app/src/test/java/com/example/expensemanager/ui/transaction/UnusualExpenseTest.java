package com.example.expensemanager.ui.transaction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;

public class UnusualExpenseTest {
    @Test
    public void usualIsTheMedianAndNeedsFiveExpenses() {
        assertEquals(-1, UnusualExpense.usual(Arrays.asList(50_000L, 60_000L, 70_000L, 80_000L)));
        // One big expense in the history does not move the median.
        assertEquals(60_000, UnusualExpense.usual(Arrays.asList(80_000L, 50_000L, 5_000_000L, 60_000L, 40_000L)));
    }

    @Test
    public void unusualNeedsThreeTimesAndAHundredThousandMore() {
        assertTrue(UnusualExpense.isUnusual(180_000, 60_000));
        assertFalse(UnusualExpense.isUnusual(170_000, 60_000)); // under 3 times
        assertFalse(UnusualExpense.isUnusual(60_000, 20_000)); // 3 times, but only 40.000 đ more
        assertFalse(UnusualExpense.isUnusual(10_000_000, -1)); // too little history
    }
}

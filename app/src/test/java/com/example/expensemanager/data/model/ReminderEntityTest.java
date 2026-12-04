package com.example.expensemanager.data.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;

public class ReminderEntityTest {
    @Test
    public void payingMovesToTheNextPeriodOrEnds() {
        // docs/data-model.md section 8, event 10: the Internet bill of 28/11 moves to 28/12.
        assertEquals("2026-12-28", reminder("2026-11-28", ReminderEntity.REPEAT_MONTHLY).nextDueDate());
        assertEquals("Short months keep the last day", "2027-02-28",
                reminder("2027-01-31", ReminderEntity.REPEAT_MONTHLY).nextDueDate());
        assertEquals("2027-11-28", reminder("2026-11-28", ReminderEntity.REPEAT_YEARLY).nextDueDate());
        assertNull(reminder("2026-11-28", ReminderEntity.REPEAT_NONE).nextDueDate());
    }

    @Test
    public void dueSoonOnlyWhileActive() {
        LocalDate today = LocalDate.of(2026, 11, 25);
        ReminderEntity late = reminder("2026-11-20", ReminderEntity.REPEAT_MONTHLY);
        assertTrue(late.isDueWithin(today, 3));
        assertTrue(reminder("2026-11-28", ReminderEntity.REPEAT_MONTHLY).isDueWithin(today, 3));
        assertFalse(reminder("2026-11-29", ReminderEntity.REPEAT_MONTHLY).isDueWithin(today, 3));
        late.isActive = false;
        assertFalse(late.isDueWithin(today, 3));
    }

    private static ReminderEntity reminder(String due, String repeat) {
        ReminderEntity reminder = new ReminderEntity();
        reminder.dueDate = due;
        reminder.repeat = repeat;
        return reminder;
    }
}

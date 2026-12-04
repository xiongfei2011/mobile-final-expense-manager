package com.example.expensemanager.ui.debt;

import static org.junit.Assert.assertEquals;
import static org.junit.Assume.assumeTrue;

import android.app.NotificationManager;
import android.content.Context;
import android.service.notification.StatusBarNotification;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.expensemanager.data.model.DebtEntity;
import com.example.expensemanager.data.model.DebtProgress;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.time.LocalDate;
import java.util.Arrays;

/** Posts a real notification, so run it on a phone where the app may notify. */
@RunWith(AndroidJUnit4.class)
public class DebtReminderTest {
    private static final LocalDate NOV_25 = LocalDate.of(2026, 11, 25);

    @Test
    public void onlyOpenDebtsDueSoonOrLateAreListed() {
        Context context = ApplicationProvider.getApplicationContext();
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        assumeTrue("Notifications are off for the app", manager.areNotificationsEnabled());

        int listed = DebtReminder.notifyDue(context, Arrays.asList(
                debt("Bình", 1_000_000, 0, "2026-11-24"),      // overdue
                debt("Dũng", 1_000_000, 400_000, "2026-11-28"), // due in 3 days
                debt("Lan", 1_000_000, 0, "2026-12-20"),        // not yet
                debt("Minh", 1_000_000, 1_000_000, "2026-11-20"), // paid off
                debt("Hoa", 1_000_000, 0, null)), NOV_25);      // no due date

        assertEquals(2, listed);
        boolean posted = false;
        for (StatusBarNotification shown : manager.getActiveNotifications()) {
            posted |= "debt_reminders".equals(shown.getNotification().getChannelId());
        }
        assertEquals(true, posted);
    }

    private static DebtProgress debt(String person, long amount, long paid, String due) {
        DebtProgress progress = new DebtProgress();
        progress.debt = new DebtEntity();
        progress.debt.personName = person;
        progress.debt.amount = amount;
        progress.debt.startDate = "2026-11-01";
        progress.debt.dueDate = due;
        progress.paid = paid;
        return progress;
    }
}

package com.example.expensemanager.ui.debt;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.example.expensemanager.MainActivity;
import com.example.expensemanager.R;
import com.example.expensemanager.data.model.DebtProgress;
import com.example.expensemanager.data.repository.DebtRepository;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.ui.navigation.Screen;
import com.example.expensemanager.util.CurrencyFormatter;
import com.example.expensemanager.util.DateRanges;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

/** Once a day, one notification listing the debts due within {@link #DAYS_AHEAD} days or already overdue. */
public class DebtReminder extends BroadcastReceiver {
    static final int DAYS_AHEAD = 3;
    private static final String CHANNEL_ID = "debt_reminders";
    private static final int NOTIFICATION_ID = 3001;

    /** Called on every app start and after each check; the same PendingIntent replaces the alarm set last time. */
    public static void schedule(Context context) {
        ZonedDateTime next = LocalDate.now(DateRanges.ZONE).atTime(8, 0).atZone(DateRanges.ZONE);
        if (!next.isAfter(ZonedDateTime.now(DateRanges.ZONE))) {
            next = next.plusDays(1);
        }
        PendingIntent check = PendingIntent.getBroadcast(context, 0, new Intent(context, DebtReminder.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        // shortcut: a reboot clears the alarm until the app is opened again; add a BOOT_COMPLETED receiver if that matters.
        // A one-hour window needs no exact-alarm permission; a repeating inexact alarm may slip by up to 18 hours.
        context.getSystemService(AlarmManager.class).setWindow(AlarmManager.RTC_WAKEUP,
                next.toInstant().toEpochMilli(), 60 * 60 * 1000L, check);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        PendingResult pending = goAsync();
        Context app = context.getApplicationContext();
        schedule(app);
        DebtRepository.getInstance(app).getAll(new RepositoryCallback<List<DebtProgress>>() {
            @Override
            public void onSuccess(List<DebtProgress> debts) {
                notifyDue(app, debts, LocalDate.now(DateRanges.ZONE));
                pending.finish();
            }

            @Override
            public void onError(Exception error) {
                pending.finish();
            }
        });
    }

    /** Returns how many debts were listed; 0 posts nothing. */
    static int notifyDue(Context context, List<DebtProgress> debts, LocalDate today) {
        List<String> lines = new ArrayList<>();
        for (DebtProgress debt : debts) {
            if (debt.isDueWithin(today, DAYS_AHEAD)) {
                lines.add(context.getString(R.string.debt_reminder_line, DebtScreen.titleOf(context, debt.debt),
                        CurrencyFormatter.formatVND(debt.remaining()), DebtScreen.format(debt.debt.dueDate)));
            }
        }
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        // False when the user denied the permission or turned the app's notifications off.
        if (lines.isEmpty() || !manager.areNotificationsEnabled()) {
            return 0;
        }
        manager.createNotificationChannel(new NotificationChannel(CHANNEL_ID,
                context.getString(R.string.debt_channel_name), NotificationManager.IMPORTANCE_DEFAULT));
        Intent open = new Intent(context, MainActivity.class)
                .putExtra(MainActivity.EXTRA_SCREEN, Screen.DEBT.name())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        Notification.InboxStyle style = new Notification.InboxStyle();
        lines.forEach(style::addLine);
        Notification notification = new Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_debt)
                .setContentTitle(context.getString(R.string.debt_reminder_title, lines.size()))
                .setContentText(lines.get(0))
                .setStyle(style)
                .setContentIntent(PendingIntent.getActivity(context, 1, open,
                        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT))
                .setAutoCancel(true)
                .build();
        // One id, so today's list replaces yesterday's.
        manager.notify(NOTIFICATION_ID, notification);
        return lines.size();
    }
}

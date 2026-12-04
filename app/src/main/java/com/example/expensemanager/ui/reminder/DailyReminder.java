package com.example.expensemanager.ui.reminder;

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
import com.example.expensemanager.data.model.ReminderWithCategory;
import com.example.expensemanager.data.repository.DebtRepository;
import com.example.expensemanager.data.repository.ReminderRepository;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.ui.debt.DebtScreen;
import com.example.expensemanager.ui.navigation.Screen;
import com.example.expensemanager.util.CurrencyFormatter;
import com.example.expensemanager.util.DateRanges;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Once a day at about 8:00: one notification for debts and one for payment reminders that are due
 * within {@link #DAYS_AHEAD} days or already late.
 */
public class DailyReminder extends BroadcastReceiver {
    static final int DAYS_AHEAD = 3;
    private static final String DEBT_CHANNEL = "debt_reminders";
    private static final String PAYMENT_CHANNEL = "payment_reminders";
    private static final int DEBT_NOTIFICATION = 3001;
    private static final int PAYMENT_NOTIFICATION = 3002;

    /** Called on every app start and after each check; the same PendingIntent replaces the alarm set last time. */
    public static void schedule(Context context) {
        ZonedDateTime next = LocalDate.now(DateRanges.ZONE).atTime(8, 0).atZone(DateRanges.ZONE);
        if (!next.isAfter(ZonedDateTime.now(DateRanges.ZONE))) {
            next = next.plusDays(1);
        }
        PendingIntent check = PendingIntent.getBroadcast(context, 0, new Intent(context, DailyReminder.class),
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
        LocalDate today = LocalDate.now(DateRanges.ZONE);
        // Both callbacks run in order on the main thread, so the second one finishes the broadcast.
        DebtRepository.getInstance(app).getAll(new RepositoryCallback<List<DebtProgress>>() {
            @Override
            public void onSuccess(List<DebtProgress> debts) {
                notifyDebts(app, debts, today);
            }

            @Override
            public void onError(Exception error) {
            }
        });
        ReminderRepository.getInstance(app).getAll(new RepositoryCallback<List<ReminderWithCategory>>() {
            @Override
            public void onSuccess(List<ReminderWithCategory> reminders) {
                notifyPayments(app, reminders, today);
                pending.finish();
            }

            @Override
            public void onError(Exception error) {
                pending.finish();
            }
        });
    }

    /** Returns how many debts were listed; 0 posts nothing. */
    static int notifyDebts(Context context, List<DebtProgress> debts, LocalDate today) {
        List<String> lines = new ArrayList<>();
        for (DebtProgress debt : debts) {
            if (debt.isDueWithin(today, DAYS_AHEAD)) {
                lines.add(context.getString(R.string.debt_reminder_line, DebtScreen.titleOf(context, debt.debt),
                        CurrencyFormatter.formatVND(debt.remaining()), DebtScreen.format(debt.debt.dueDate)));
            }
        }
        post(context, lines, DEBT_CHANNEL, R.string.debt_channel_name, DEBT_NOTIFICATION,
                R.string.debt_reminder_title, R.drawable.ic_debt, Screen.DEBT);
        return lines.size();
    }

    /** Returns how many reminders were listed; 0 posts nothing. */
    static int notifyPayments(Context context, List<ReminderWithCategory> reminders, LocalDate today) {
        List<String> lines = new ArrayList<>();
        for (ReminderWithCategory item : reminders) {
            if (item.reminder.isDueWithin(today, DAYS_AHEAD)) {
                lines.add(ReminderScreen.describe(context, item.reminder));
            }
        }
        post(context, lines, PAYMENT_CHANNEL, R.string.reminder_channel_name, PAYMENT_NOTIFICATION,
                R.string.reminder_notification_title, R.drawable.ic_reminder, Screen.REMINDER);
        return lines.size();
    }

    private static void post(Context context, List<String> lines, String channel, int channelName, int id,
                             int title, int icon, Screen screen) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        // False when the user denied the permission or turned the app's notifications off.
        if (lines.isEmpty() || !manager.areNotificationsEnabled()) {
            return;
        }
        manager.createNotificationChannel(new NotificationChannel(channel,
                context.getString(channelName), NotificationManager.IMPORTANCE_DEFAULT));
        Intent open = new Intent(context, MainActivity.class)
                .putExtra(MainActivity.EXTRA_SCREEN, screen.name())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        Notification.InboxStyle style = new Notification.InboxStyle();
        lines.forEach(style::addLine);
        Notification notification = new Notification.Builder(context, channel)
                .setSmallIcon(icon)
                .setContentTitle(context.getString(title, lines.size()))
                .setContentText(lines.get(0))
                .setStyle(style)
                // A request code per screen, so the two notifications do not share one PendingIntent.
                .setContentIntent(PendingIntent.getActivity(context, id, open,
                        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT))
                .setAutoCancel(true)
                .build();
        // One id each, so today's list replaces yesterday's.
        manager.notify(id, notification);
    }
}

package com.example.expensemanager.ui.reminder;

import com.example.expensemanager.util.MoneyUtils;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.Icon;
import android.net.Uri;

import androidx.annotation.Nullable;

import com.example.expensemanager.MainActivity;
import com.example.expensemanager.R;
import com.example.expensemanager.data.model.DebtProgress;
import com.example.expensemanager.data.model.ReminderWithCategory;
import com.example.expensemanager.data.repository.DebtRepository;
import com.example.expensemanager.data.repository.ReminderRepository;
import com.example.expensemanager.data.repository.ReportRepository;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.ui.debt.DebtScreen;
import com.example.expensemanager.ui.navigation.Screen;
import com.example.expensemanager.ui.report.MonthReport;
import com.example.expensemanager.ui.report.ReportInsights;
import com.example.expensemanager.util.AppExecutors;
import com.example.expensemanager.util.DateRanges;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Once a day at about 8:00: one notification for debts and one for payment reminders that are due
 * within {@link #DAYS_AHEAD} days or already late; on the first check of a month, last month's report.
 */
public class DailyReminder extends BroadcastReceiver {
    static final int DAYS_AHEAD = 3;
    private static final String DEBT_CHANNEL = "debt_reminders";
    private static final String PAYMENT_CHANNEL = "payment_reminders";
    private static final int DEBT_NOTIFICATION = 3001;
    private static final int PAYMENT_NOTIFICATION = 3002;
    private static final String REPORT_CHANNEL = "monthly_report";
    private static final int REPORT_NOTIFICATION = 3003;
    private static final int PAYMENT_SMS_REQUEST = 3004;
    private static final String PREFS = "daily_reminder";
    private static final String KEY_REPORTED_MONTH = "reported_month";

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
        AtomicInteger left = new AtomicInteger(2); // the reminders chain and the monthly report
        Runnable done = () -> {
            if (left.decrementAndGet() == 0) {
                pending.finish();
            }
        };
        AppExecutors.getInstance().io().execute(() -> {
            try {
                notifyMonthlyReport(app, today);
            } finally {
                done.run();
            }
        });
        // Both callbacks run in order on the main thread, so the second one ends this chain.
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
                List<String> lines = paymentLines(app, reminders, today);
                // The broadcast stays open until the mail is handed over, so Android does not stop it halfway.
                EmailReminder.sendIfOn(app, paymentTitle(app, lines.size()), lines, done);
            }

            @Override
            public void onError(Exception error) {
                done.run();
            }
        });
    }

    /** Returns how many debts were listed; 0 posts nothing. */
    static int notifyDebts(Context context, List<DebtProgress> debts, LocalDate today) {
        List<String> lines = new ArrayList<>();
        for (DebtProgress debt : debts) {
            if (debt.isDueWithin(today, DAYS_AHEAD)) {
                lines.add(context.getString(R.string.debt_reminder_line, DebtScreen.titleOf(context, debt.debt),
                        MoneyUtils.formatVND(debt.remaining()), DebtScreen.format(debt.debt.dueDate)));
            }
        }
        post(context, lines, DEBT_CHANNEL, R.string.debt_channel_name, DEBT_NOTIFICATION,
                context.getString(R.string.debt_reminder_title, lines.size()), R.drawable.ic_debt, Screen.DEBT);
        return lines.size();
    }

    /** Returns how many reminders were listed; 0 posts nothing. */
    static int notifyPayments(Context context, List<ReminderWithCategory> reminders, LocalDate today) {
        List<String> lines = paymentLines(context, reminders, today);
        String title = paymentTitle(context, lines.size());
        post(context, lines, PAYMENT_CHANNEL, R.string.reminder_channel_name, PAYMENT_NOTIFICATION, title,
                R.drawable.ic_reminder, Screen.REMINDER, lines.isEmpty() ? null : smsAction(context, title, lines));
        return lines.size();
    }

    /** One line per reminder due within {@link #DAYS_AHEAD} days or late. */
    public static List<String> paymentLines(Context context, List<ReminderWithCategory> reminders, LocalDate today) {
        List<String> lines = new ArrayList<>();
        for (ReminderWithCategory item : reminders) {
            if (item.reminder.isDueWithin(today, DAYS_AHEAD)) {
                lines.add(ReminderScreen.describe(context, item.reminder));
            }
        }
        return lines;
    }

    public static String paymentTitle(Context context, int count) {
        return context.getString(R.string.reminder_notification_title, count);
    }

    /**
     * Opens the phone's messaging app with the reminders already typed; the user picks who gets it
     * (say, a flatmate who shares the rent) and sends it. No SMS permission, nothing sent by the app.
     */
    private static Notification.Action smsAction(Context context, String title, List<String> lines) {
        Intent sms = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))
                .putExtra("sms_body", title + System.lineSeparator() + String.join(System.lineSeparator(), lines))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent open = PendingIntent.getActivity(context, PAYMENT_SMS_REQUEST, sms,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Action.Builder(Icon.createWithResource(context, R.drawable.ic_reminder),
                context.getString(R.string.reminder_send_sms), open).build();
    }

    /**
     * Last month's totals and insights, once per month: the first check after the month ends sends
     * it, even if the phone was off on the 1st. Blocks: call it off the main thread.
     */
    static void notifyMonthlyReport(Context context, LocalDate today) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        YearMonth last = YearMonth.from(today).minusMonths(1);
        if (last.toString().equals(prefs.getString(KEY_REPORTED_MONTH, null))) {
            return;
        }
        long from = DateRanges.month(last.minusMonths(ReportRepository.COMPARED_MONTHS - 1)).from;
        MonthReport report = new MonthReport(last,
                ReportRepository.getInstance(context).getRows(from, DateRanges.month(last).to));
        prefs.edit().putString(KEY_REPORTED_MONTH, last.toString()).apply();
        if (report.isEmpty()) {
            return;
        }
        List<String> lines = new ArrayList<>();
        lines.add(context.getString(R.string.monthly_report_summary,
                MoneyUtils.formatVND(report.income), MoneyUtils.formatVND(report.expense)));
        lines.addAll(ReportInsights.describe(context, report));
        post(context, lines, REPORT_CHANNEL, R.string.monthly_report_channel, REPORT_NOTIFICATION,
                context.getString(R.string.monthly_report_title, last.getMonthValue(), last.getYear()),
                R.drawable.ic_report, Screen.REPORT);
    }

    /** One notification that opens {@code screen}; nothing when {@code lines} is empty or notifications are off. */
    public static void post(Context context, List<String> lines, String channel, int channelName, int id,
                            String title, int icon, Screen screen) {
        post(context, lines, channel, channelName, id, title, icon, screen, null);
    }

    private static void post(Context context, List<String> lines, String channel, int channelName, int id,
                             String title, int icon, Screen screen, @Nullable Notification.Action action) {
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
        Notification.Builder notification = new Notification.Builder(context, channel)
                .setSmallIcon(icon)
                .setContentTitle(title)
                .setContentText(lines.get(0))
                .setStyle(style)
                // A request code per screen, so the two notifications do not share one PendingIntent.
                .setContentIntent(PendingIntent.getActivity(context, id, open,
                        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT))
                .setAutoCancel(true);
        if (action != null) {
            notification.addAction(action);
        }
        // One id each, so a new list replaces the last one.
        manager.notify(id, notification.build());
    }
}

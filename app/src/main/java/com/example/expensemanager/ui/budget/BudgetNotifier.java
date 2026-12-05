package com.example.expensemanager.ui.budget;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import com.example.expensemanager.MainActivity;
import com.example.expensemanager.R;
import com.example.expensemanager.data.model.BudgetProgress;
import com.example.expensemanager.data.model.TransactionEntity;
import com.example.expensemanager.data.repository.BudgetRepository;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.ui.navigation.Screen;
import com.example.expensemanager.util.CurrencyFormatter;

import java.util.List;

/** Posts one Android notification per budget that a saved expense pushed past 80% or 100%. */
public final class BudgetNotifier {
    private static final String CHANNEL_ID = "budget_alerts";

    private BudgetNotifier() {
    }

    /** Call after a transaction is saved; notifies for each budget it pushed past a threshold. */
    public static void checkAfterSave(Context context, TransactionEntity saved) {
        Context appContext = context.getApplicationContext(); // the screen may close before the check ends
        BudgetRepository.getInstance(appContext).findCrossedBy(saved, new RepositoryCallback<List<BudgetProgress>>() {
            @Override
            public void onSuccess(List<BudgetProgress> crossed) {
                notifyCrossed(appContext, crossed);
            }

            @Override
            public void onError(Exception error) {
                // The transaction is already saved; a missed alert must not report a failure.
            }
        });
    }

    static void notifyCrossed(Context context, List<BudgetProgress> crossed) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        // False when the user denied the permission or turned the app's notifications off.
        if (crossed.isEmpty() || !manager.areNotificationsEnabled()) {
            return;
        }
        manager.createNotificationChannel(new NotificationChannel(CHANNEL_ID,
                context.getString(R.string.budget_channel_name), NotificationManager.IMPORTANCE_DEFAULT));

        Intent open = new Intent(context, MainActivity.class)
                .putExtra(MainActivity.EXTRA_SCREEN, Screen.BUDGET.name())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent tap = PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        for (BudgetProgress progress : crossed) {
            String name = BudgetAdapter.nameOf(context, progress);
            String title = progress.remaining() <= 0
                    ? context.getString(R.string.budget_alert_over_title, name)
                    : context.getString(R.string.budget_alert_warning_title, name, progress.percent());
            String text = context.getString(R.string.budget_alert_text,
                    CurrencyFormatter.formatVND(progress.spent),
                    CurrencyFormatter.formatVND(progress.budget.limitAmount));
            String advice = BudgetAdapter.adviceOf(context, progress);
            Notification notification = new Notification.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_budget)
                    .setContentTitle(title)
                    .setContentText(text)
                    // Expanded, the alert also says how much is left to spend per day.
                    .setStyle(new Notification.BigTextStyle().bigText(advice == null ? text : text + System.lineSeparator() + advice))
                    .setContentIntent(tap)
                    .setAutoCancel(true)
                    .build();
            // One id per budget, so a new alert for the same budget replaces the old one.
            manager.notify(progress.budget.id.hashCode(), notification);
        }
    }
}

package com.example.expensemanager;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import androidx.appcompat.app.AppCompatDelegate;

import com.example.expensemanager.data.repository.ExchangeRateRepository;
import com.example.expensemanager.data.sync.CloudSync;
import com.example.expensemanager.ui.reminder.DailyReminder;
import com.example.expensemanager.ui.settings.AppLock;
import com.example.expensemanager.ui.settings.AppSettings;

/** Applies the saved settings before any screen opens, whichever screen Android restores first. */
public class ExpenseApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        AppCompatDelegate.setDefaultNightMode(AppSettings.nightMode(this));
        AppLock.install(this);
        DailyReminder.schedule(this);
        ExchangeRateRepository.getInstance(this).refreshIfStale();
        CloudSync.syncNow(this, null); // does nothing until someone signs in
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityPreCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
                // Before setContentView, so every screen and dialog is drawn in the picked accent.
                AppSettings.applyAccent(activity);
            }

            @Override
            public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
            }

            @Override
            public void onActivityStarted(@NonNull Activity activity) {
            }

            @Override
            public void onActivityResumed(@NonNull Activity activity) {
            }

            @Override
            public void onActivityPaused(@NonNull Activity activity) {
            }

            @Override
            public void onActivityStopped(@NonNull Activity activity) {
            }

            @Override
            public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {
            }

            @Override
            public void onActivityDestroyed(@NonNull Activity activity) {
            }
        });
    }
}

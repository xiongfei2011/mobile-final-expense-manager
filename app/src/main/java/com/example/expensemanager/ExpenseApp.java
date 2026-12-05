package com.example.expensemanager;

import com.example.expensemanager.data.local.DefaultCategories;
import androidx.annotation.StringRes;
import android.content.res.Configuration;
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

public class ExpenseApp extends Application {
    private static ExpenseApp instance;

    public static String text(@StringRes int id, Object... args) {
        if (instance == null) {
            return "#" + id;
        }
        return args.length == 0 ? instance.getString(id) : instance.getString(id, args);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        DefaultCategories.applyLanguage(this);
        AppCompatDelegate.setDefaultNightMode(AppSettings.nightMode(this));
        AppLock.install(this);
        DailyReminder.schedule(this);
        ExchangeRateRepository.getInstance(this).refreshIfStale();
        CloudSync.syncWheneverOnline(this);
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityPreCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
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

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        DefaultCategories.applyLanguage(this);
    }
}

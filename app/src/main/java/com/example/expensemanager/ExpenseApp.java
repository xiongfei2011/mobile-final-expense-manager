package com.example.expensemanager;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

import com.example.expensemanager.ui.debt.DebtReminder;
import com.example.expensemanager.ui.settings.AppLock;
import com.example.expensemanager.ui.settings.AppSettings;

/** Applies the saved settings before any screen opens, whichever screen Android restores first. */
public class ExpenseApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        AppCompatDelegate.setDefaultNightMode(AppSettings.nightMode(this));
        AppLock.install(this);
        DebtReminder.schedule(this);
    }
}

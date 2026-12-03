package com.example.expensemanager.ui.settings;

import android.view.View;
import android.widget.RadioGroup;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.example.expensemanager.R;
import com.google.android.material.materialswitch.MaterialSwitch;

/**
 * The Settings screen. Created once in MainActivity.onCreate; {@link #bind} runs each time its
 * layout is inflated. Everything is read from {@link AppSettings}, so nothing needs unbinding.
 */
public class SettingsScreen {
    private final AppCompatActivity activity;

    public SettingsScreen(AppCompatActivity activity) {
        this.activity = activity;
    }

    public void bind(View root) {
        RadioGroup theme = root.findViewById(R.id.settings_theme);
        int mode = AppSettings.nightMode(activity);
        theme.check(mode == AppCompatDelegate.MODE_NIGHT_NO ? R.id.settings_theme_light
                : mode == AppCompatDelegate.MODE_NIGHT_YES ? R.id.settings_theme_dark : R.id.settings_theme_system);
        theme.setOnCheckedChangeListener((group, checkedId) -> AppSettings.setNightMode(activity,
                checkedId == R.id.settings_theme_light ? AppCompatDelegate.MODE_NIGHT_NO
                        : checkedId == R.id.settings_theme_dark ? AppCompatDelegate.MODE_NIGHT_YES
                        : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM));

        MaterialSwitch lock = root.findViewById(R.id.settings_app_lock);
        lock.setChecked(AppSettings.isAppLockOn(activity));
        // A click has already flipped the switch; it is flipped back unless the change is confirmed.
        lock.setOnClickListener(v -> {
            boolean turnOn = lock.isChecked();
            lock.setChecked(!turnOn);
            if (turnOn && !AppLock.isAvailable(activity)) {
                new AlertDialog.Builder(activity)
                        .setTitle(R.string.settings_app_lock)
                        .setMessage(R.string.settings_app_lock_unavailable)
                        .setPositiveButton(android.R.string.ok, null)
                        .show();
                return;
            }
            // Turning it off also needs the owner, or anyone holding the unlocked phone could disable it.
            AppLock.confirm(activity, () -> {
                AppSettings.setAppLock(activity, turnOn);
                lock.setChecked(turnOn);
            }, () -> { });
        });
    }
}

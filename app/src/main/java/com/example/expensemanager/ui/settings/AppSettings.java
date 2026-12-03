package com.example.expensemanager.ui.settings;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

/**
 * Per-device preferences. Kept out of Room on purpose: they belong to this phone, not to the
 * user's data, and adding them to the database would need a schema version bump.
 */
public final class AppSettings {
    private static final String FILE = "settings";
    private static final String KEY_NIGHT_MODE = "night_mode";
    private static final String KEY_APP_LOCK = "app_lock";

    private AppSettings() {
    }

    /** One of {@link AppCompatDelegate}'s MODE_NIGHT_ constants; follows the phone by default. */
    public static int nightMode(Context context) {
        return prefs(context).getInt(KEY_NIGHT_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    /** Saves and applies the mode; AppCompat recreates the open activities in the new colours. */
    public static void setNightMode(Context context, int mode) {
        prefs(context).edit().putInt(KEY_NIGHT_MODE, mode).apply();
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    public static boolean isAppLockOn(Context context) {
        return prefs(context).getBoolean(KEY_APP_LOCK, false);
    }

    static void setAppLock(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_APP_LOCK, on).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }
}

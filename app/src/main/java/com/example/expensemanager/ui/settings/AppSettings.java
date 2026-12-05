package com.example.expensemanager.ui.settings;

import com.example.expensemanager.util.DateRanges;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;

import com.example.expensemanager.R;
import com.example.expensemanager.data.model.ExchangeRateEntity;
import com.example.expensemanager.data.repository.ExchangeRateRepository;
import com.example.expensemanager.ui.report.IncomePlan;
import com.example.expensemanager.util.MoneyUtils;

import java.util.Arrays;

/**
 * Per-device preferences. Kept out of Room on purpose: they belong to this phone, not to the
 * user's data, and adding them to the database would need a schema version bump.
 */
public final class AppSettings {
    private static final String FILE = "settings";
    private static final String KEY_NIGHT_MODE = "night_mode";
    private static final String KEY_APP_LOCK = "app_lock";
    private static final String KEY_ACCENT = "accent";
    private static final String KEY_DISPLAY_CURRENCY = "display_currency";
    private static final String KEY_INCOME_PLAN = "income_plan";
    private static final String KEY_EMAIL_REMINDER = "email_reminder";

    /** Accent names in the order of the Settings radio buttons; the first is the theme's own teal. */
    static final String[] ACCENTS = {"teal", "blue", "purple", "orange", "pink"};
    private static final int[] OVERLAYS = {0, R.style.ThemeOverlay_ExpenseManager_Blue,
            R.style.ThemeOverlay_ExpenseManager_Purple, R.style.ThemeOverlay_ExpenseManager_Orange,
            R.style.ThemeOverlay_ExpenseManager_Pink};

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

    /** Whether the 08:00 payment reminders are also mailed (EmailReminder); off by default. */
    public static boolean isEmailReminderOn(Context context) {
        return prefs(context).getBoolean(KEY_EMAIL_REMINDER, false);
    }

    static void setEmailReminder(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_EMAIL_REMINDER, on).apply();
    }

    /** Index into {@link #ACCENTS}; an unknown saved name falls back to the default. */
    static int accent(Context context) {
        return Math.max(0, Arrays.asList(ACCENTS).indexOf(prefs(context).getString(KEY_ACCENT, ACCENTS[0])));
    }

    static void setAccent(Context context, int index) {
        prefs(context).edit().putString(KEY_ACCENT, ACCENTS[index]).apply();
    }

    public static String displayCurrency(Context context) {
        String code = prefs(context).getString(KEY_DISPLAY_CURRENCY, MoneyUtils.VND);
        return MoneyUtils.SUPPORTED_CURRENCIES.contains(code) ? code : MoneyUtils.VND;
    }

    public static void setDisplayCurrency(Context context, String currency) {
        if (MoneyUtils.SUPPORTED_CURRENCIES.contains(currency)) {
            prefs(context).edit().putString(KEY_DISPLAY_CURRENCY, currency).apply();
        }
    }

    /** Short status line for Dashboard/Report when a non-VND display currency is selected, or null for VND. */
    @Nullable
    public static String displayCurrencyNote(Context context, String displayCurrency,
                                             @Nullable ExchangeRateEntity rate) {
        if (MoneyUtils.VND.equals(displayCurrency)) {
            return null;
        }
        if (rate == null) {
            return context.getString(R.string.currency_display_fallback_note, displayCurrency);
        }
        String date = DateRanges.formatDateTime(rate.updatedAt);
        if (ExchangeRateRepository.isStale(rate, System.currentTimeMillis())) {
            return context.getString(R.string.currency_display_stale_note, displayCurrency, date);
        }
        return context.getString(R.string.currency_display_note, displayCurrency, rate.rateToVnd, date);
    }

    /** Needs, wants and savings shares of income; 50/30/20 until the user sets their own. */
    public static int[] incomePlan(Context context) {
        String saved = prefs(context).getString(KEY_INCOME_PLAN, null);
        if (saved != null) {
            try {
                String[] parts = saved.split(",");
                int[] percents = {Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2])};
                if (IncomePlan.isValid(percents)) {
                    return percents;
                }
            } catch (RuntimeException unreadable) {
                // fall back to the rule below
            }
        }
        return IncomePlan.RULE_50_30_20.clone();
    }

    public static void setIncomePlan(Context context, int[] percents) {
        if (IncomePlan.isValid(percents)) {
            prefs(context).edit().putString(KEY_INCOME_PLAN,
                    percents[0] + "," + percents[1] + "," + percents[2]).apply();
        }
    }

    /** Puts the picked accent over the activity's theme; call before the activity inflates any view. */
    public static void applyAccent(Activity activity) {
        int overlay = OVERLAYS[accent(activity)];
        if (overlay != 0) {
            activity.getTheme().applyStyle(overlay, true);
        }
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }
}

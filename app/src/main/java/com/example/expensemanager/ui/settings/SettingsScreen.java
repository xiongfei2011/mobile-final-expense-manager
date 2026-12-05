package com.example.expensemanager.ui.settings;

import androidx.core.os.LocaleListCompat;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.example.expensemanager.MainActivity;
import com.example.expensemanager.R;
import com.example.expensemanager.data.model.ExchangeRateEntity;
import com.example.expensemanager.data.model.ReminderWithCategory;
import com.example.expensemanager.data.repository.ExchangeRateRepository;
import com.example.expensemanager.data.repository.ReminderRepository;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.data.sync.CloudSync;
import com.example.expensemanager.ui.account.LoginActivity;
import com.example.expensemanager.ui.reminder.DailyReminder;
import com.example.expensemanager.ui.reminder.EmailReminder;
import com.example.expensemanager.ui.report.ReportExporter;
import com.example.expensemanager.util.AppExecutors;
import com.example.expensemanager.util.DateRanges;
import com.example.expensemanager.util.MoneyUtils;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.io.File;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Settings screen. Created once in MainActivity.onCreate; {@link #bind} runs each time its
 * layout is inflated and {@link #unbind} when it is removed, which stops following the signed-in account.
 */
public class SettingsScreen {
    private final AppCompatActivity activity;
    private final ActivityResultLauncher<String[]> pickBackup;
    private final ExchangeRateRepository rateRepository;
    private Map<String, ExchangeRateEntity> ratesByCurrency = new HashMap<>();
    @Nullable
    private View root;
    @Nullable
    private FirebaseAuth.AuthStateListener accountListener;

    public SettingsScreen(AppCompatActivity activity) {
        this.activity = activity;
        this.rateRepository = ExchangeRateRepository.getInstance(activity);
        // Registered here because a launcher must exist before the activity starts.
        pickBackup = activity.registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
            if (uri != null) {
                confirmRestore(uri);
            }
        });
        rateRepository.observeAll().observe(activity, rates -> {
            ratesByCurrency = ExchangeRateRepository.toMap(rates);
            renderRatesStatus();
        });
        // The listener holds this screen's views; MainActivity only unbinds when it switches screens.
        activity.getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override
            public void onDestroy(@NonNull LifecycleOwner owner) {
                unbind();
            }
        });
    }

    public void unbind() {
        root = null;
        if (accountListener != null) {
            FirebaseAuth.getInstance().removeAuthStateListener(accountListener);
            accountListener = null;
        }
    }

    public void bind(View screenRoot) {
        root = screenRoot;
        TextView accountStatus = root.findViewById(R.id.settings_account_status);
        Button accountAction = root.findViewById(R.id.settings_account_action);
        TextView syncStatus = root.findViewById(R.id.settings_sync_status);
        Button sync = root.findViewById(R.id.settings_sync);
        sync.setOnClickListener(v -> syncNow(syncStatus, sync));
        MaterialSwitch emailReminder = root.findViewById(R.id.settings_email_reminder);
        Button emailTest = root.findViewById(R.id.settings_email_test);
        emailReminder.setOnClickListener(v -> setEmailReminder(emailReminder));
        emailTest.setOnClickListener(v -> sendTestEmail(emailTest));
        // Called at once with the current account, then after every sign-in and sign-out.
        accountListener = auth -> {
            FirebaseUser user = auth.getCurrentUser();
            showAccount(user, accountStatus, accountAction);
            syncStatus.setVisibility(user != null ? View.VISIBLE : View.GONE);
            sync.setVisibility(user != null ? View.VISIBLE : View.GONE);
            boolean mailable = EmailReminder.isSetUp() && user != null && !TextUtils.isEmpty(user.getEmail());
            emailReminder.setVisibility(mailable ? View.VISIBLE : View.GONE);
            emailTest.setVisibility(mailable ? View.VISIBLE : View.GONE);
            emailReminder.setChecked(AppSettings.isEmailReminderOn(activity));
            if (user != null) {
                showLastSync(user, syncStatus);
            }
        };
        FirebaseAuth.getInstance().addAuthStateListener(accountListener);

        RadioGroup theme = root.findViewById(R.id.settings_theme);
        int mode = AppSettings.nightMode(activity);
        theme.check(mode == AppCompatDelegate.MODE_NIGHT_NO ? R.id.settings_theme_light
                : mode == AppCompatDelegate.MODE_NIGHT_YES ? R.id.settings_theme_dark : R.id.settings_theme_system);
        theme.setOnCheckedChangeListener((group, checkedId) -> AppSettings.setNightMode(activity,
                checkedId == R.id.settings_theme_light ? AppCompatDelegate.MODE_NIGHT_NO
                        : checkedId == R.id.settings_theme_dark ? AppCompatDelegate.MODE_NIGHT_YES
                        : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM));

        RadioGroup language = root.findViewById(R.id.settings_language);
        String picked = AppCompatDelegate.getApplicationLocales().toLanguageTags();
        language.check(picked.startsWith("vi") ? R.id.settings_language_vi
                : picked.startsWith("en") ? R.id.settings_language_en : R.id.settings_language_system);
        // Android saves the choice and redraws every screen in it; an empty list follows the phone.
        language.setOnCheckedChangeListener((group, checkedId) -> AppCompatDelegate.setApplicationLocales(
                LocaleListCompat.forLanguageTags(checkedId == R.id.settings_language_vi ? "vi"
                        : checkedId == R.id.settings_language_en ? "en" : "")));

        RadioGroup accent = root.findViewById(R.id.settings_accent);
        accent.check(accent.getChildAt(AppSettings.accent(activity)).getId());
        accent.setOnCheckedChangeListener((group, checkedId) -> {
            AppSettings.setAccent(activity, group.indexOfChild(group.findViewById(checkedId)));
            activity.recreate(); // the theme is read when an activity is created
        });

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

        root.findViewById(R.id.settings_export_all).setOnClickListener(v -> ReportExporter.shareAll(activity));
        root.findViewById(R.id.settings_backup).setOnClickListener(v -> backup());
        root.findViewById(R.id.settings_restore).setOnClickListener(v -> pickBackup.launch(new String[]{"*/*"}));

        Spinner currencySpinner = root.findViewById(R.id.settings_display_currency);
        ArrayAdapter<String> currencyAdapter = new ArrayAdapter<>(
                activity, android.R.layout.simple_spinner_dropdown_item, MoneyUtils.SUPPORTED_CURRENCIES);
        currencySpinner.setAdapter(currencyAdapter);
        String savedCurrency = AppSettings.displayCurrency(activity);
        currencySpinner.setSelection(Math.max(0, MoneyUtils.SUPPORTED_CURRENCIES.indexOf(savedCurrency)));
        currencySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String chosen = MoneyUtils.SUPPORTED_CURRENCIES.get(position);
                if (!chosen.equals(AppSettings.displayCurrency(activity))) {
                    AppSettings.setDisplayCurrency(activity, chosen);
                    renderRatesStatus();
                    if (!MoneyUtils.VND.equals(chosen) && ratesByCurrency.get(chosen) == null) {
                        rateRepository.refreshIfStale();
                    }
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        Button refreshRates = root.findViewById(R.id.settings_rates_refresh);
        refreshRates.setOnClickListener(v -> refreshRatesNow(refreshRates));
        renderRatesStatus();
    }

    private void refreshRatesNow(Button button) {
        button.setEnabled(false);
        button.setText(R.string.settings_rates_refreshing);
        rateRepository.refreshNow(new RepositoryCallback<Long>() {
            @Override
            public void onSuccess(Long updatedAt) {
                if (root != null) {
                    button.setEnabled(true);
                    button.setText(R.string.settings_rates_refresh);
                    renderRatesStatus();
                }
                Toast.makeText(activity.getApplicationContext(), R.string.tx_rate_updated, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(Exception error) {
                if (root != null) {
                    button.setEnabled(true);
                    button.setText(R.string.settings_rates_refresh);
                    renderRatesStatus();
                }
                Toast.makeText(activity.getApplicationContext(), R.string.tx_rate_update_failed, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void renderRatesStatus() {
        if (root == null) {
            return;
        }
        TextView status = root.findViewById(R.id.settings_rates_status);
        String displayCurrency = AppSettings.displayCurrency(activity);
        ExchangeRateEntity selectedRate = ratesByCurrency.get(displayCurrency);
        if (!MoneyUtils.VND.equals(displayCurrency) && selectedRate == null) {
            status.setText(activity.getString(R.string.settings_rates_missing_selected, displayCurrency));
            status.setTextColor(ContextCompat.getColor(activity, R.color.expense));
            return;
        }
        long latest = 0;
        for (ExchangeRateEntity rate : ratesByCurrency.values()) {
            if (rate.updatedAt > latest) {
                latest = rate.updatedAt;
            }
        }
        if (latest == 0) {
            status.setText(R.string.settings_rates_never);
            status.setTextColor(ContextCompat.getColor(activity, R.color.on_surface_variant));
            return;
        }
        String formatted = DateRanges.formatDateTime(latest);
        boolean stale = (System.currentTimeMillis() - latest) > ExchangeRateRepository.STALE_AFTER_MS;
        status.setText(activity.getString(stale ? R.string.settings_rates_stale : R.string.settings_rates_updated_at,
                formatted));
        status.setTextColor(ContextCompat.getColor(activity,
                stale ? R.color.warning : R.color.on_surface_variant));
    }

    private void showAccount(@Nullable FirebaseUser user, TextView status, Button action) {
        if (user == null) {
            status.setText(R.string.settings_account_signed_out);
            action.setText(R.string.settings_sign_in);
            action.setOnClickListener(v -> activity.startActivity(new Intent(activity, LoginActivity.class)));
            return;
        }
        String email = user.getEmail();
        status.setText(activity.getString(R.string.settings_account_signed_in,
                email != null && !email.isEmpty() ? email : user.getPhoneNumber()));
        action.setText(R.string.settings_sign_out);
        action.setOnClickListener(v -> {
            action.setEnabled(false);
            CloudSync.signOut(activity, new RepositoryCallback<Void>() {
                @Override
                public void onSuccess(Void unused) {
                    action.setEnabled(true);
                    Toast.makeText(activity, R.string.settings_signed_out, Toast.LENGTH_SHORT).show();
                }

                @Override
                public void onError(Exception error) {
                    action.setEnabled(true);
                    // Offline: the data stays here and is kept out of any other account until this one returns.
                    new AlertDialog.Builder(activity)
                            .setTitle(R.string.settings_sign_out_unsynced_title)
                            .setMessage(R.string.settings_sign_out_unsynced)
                            .setPositiveButton(R.string.settings_sign_out, (d, w) -> {
                                FirebaseAuth.getInstance().signOut();
                                Toast.makeText(activity, R.string.settings_signed_out, Toast.LENGTH_SHORT).show();
                            })
                            .setNegativeButton(R.string.action_cancel, null)
                            .show();
                }
            });
        });
    }

    /**
     * The script only mails verified addresses, so turning it on first checks the account; an
     * unverified one gets Firebase's verification mail and the switch stays off until then.
     */
    private void setEmailReminder(MaterialSwitch toggle) {
        boolean turnOn = toggle.isChecked();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (!turnOn || user == null) {
            AppSettings.setEmailReminder(activity, false);
            toggle.setChecked(false);
            return;
        }
        toggle.setChecked(false);
        toggle.setEnabled(false);
        // Reload first: the user may have clicked the verification link since signing in.
        user.reload().addOnCompleteListener(activity, reloaded -> {
            toggle.setEnabled(true);
            if (user.isEmailVerified()) {
                AppSettings.setEmailReminder(activity, true);
                toggle.setChecked(true);
                return;
            }
            user.sendEmailVerification().addOnCompleteListener(activity, sent -> new AlertDialog.Builder(activity)
                    .setTitle(R.string.settings_email_reminder)
                    .setMessage(sent.isSuccessful()
                            ? activity.getString(R.string.settings_email_verify_sent, user.getEmail())
                            : activity.getString(R.string.settings_email_verify_failed))
                    .setPositiveButton(android.R.string.ok, null)
                    .show());
        });
    }

    /** Mails the reminders due now, or a test line when none are, so the setup can be checked at once. */
    private void sendTestEmail(Button button) {
        button.setEnabled(false);
        Context app = activity.getApplicationContext();
        ReminderRepository.getInstance(app).getAll(new RepositoryCallback<List<ReminderWithCategory>>() {
            @Override
            public void onSuccess(List<ReminderWithCategory> reminders) {
                List<String> due = DailyReminder.paymentLines(app, reminders, LocalDate.now(DateRanges.ZONE));
                List<String> lines = due.isEmpty()
                        ? Collections.singletonList(app.getString(R.string.settings_email_test_line)) : due;
                EmailReminder.send(DailyReminder.paymentTitle(app, due.size()), lines, new RepositoryCallback<Void>() {
                    @Override
                    public void onSuccess(Void unused) {
                        button.setEnabled(true);
                        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                        Toast.makeText(app, app.getString(R.string.settings_email_test_sent,
                                user != null ? user.getEmail() : ""), Toast.LENGTH_LONG).show();
                    }

                    @Override
                    public void onError(Exception error) {
                        button.setEnabled(true);
                        String message = EmailReminder.NOT_VERIFIED.equals(error.getMessage())
                                ? app.getString(R.string.settings_email_not_verified)
                                : app.getString(R.string.settings_email_test_failed, error.getMessage());
                        Toast.makeText(app, message, Toast.LENGTH_LONG).show();
                    }
                });
            }

            @Override
            public void onError(Exception error) {
                button.setEnabled(true);
                Toast.makeText(app, app.getString(R.string.settings_email_test_failed, error.getMessage()),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void syncNow(TextView status, Button sync) {
        sync.setEnabled(false);
        sync.setText(R.string.settings_syncing);
        CloudSync.syncNow(activity, new RepositoryCallback<Integer>() {
            @Override
            public void onSuccess(Integer pulled) {
                done();
                Toast.makeText(activity, activity.getString(R.string.settings_sync_done, pulled),
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(Exception error) {
                done();
                Toast.makeText(activity, R.string.settings_sync_failed, Toast.LENGTH_LONG).show();
            }

            private void done() {
                sync.setEnabled(true);
                sync.setText(R.string.settings_sync);
                FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                if (user != null) {
                    showLastSync(user, status);
                }
            }
        });
    }

    private void showLastSync(FirebaseUser user, TextView status) {
        long last = CloudSync.lastSyncedAt(activity, user.getUid());
        status.setText(last == 0 ? activity.getString(R.string.settings_sync_never)
                : activity.getString(R.string.settings_sync_last, DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")
                .withZone(DateRanges.ZONE).format(Instant.ofEpochMilli(last))));
    }

    private void backup() {
        Context app = activity.getApplicationContext();
        AppExecutors executors = AppExecutors.getInstance();
        executors.io().execute(() -> {
            try {
                File file = DatabaseBackup.export(app);
                Uri uri = FileProvider.getUriForFile(app, app.getPackageName() + ".fileprovider", file);
                executors.main().execute(() -> {
                    Intent send = new Intent(Intent.ACTION_SEND)
                            .setType("application/octet-stream")
                            .putExtra(Intent.EXTRA_STREAM, uri)
                            .putExtra(Intent.EXTRA_SUBJECT, file.getName())
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    activity.startActivity(Intent.createChooser(send, app.getString(R.string.settings_backup)));
                });
            } catch (RuntimeException error) {
                executors.main().execute(() ->
                        Toast.makeText(app, R.string.settings_backup_failed, Toast.LENGTH_LONG).show());
            }
        });
    }

    private void confirmRestore(Uri uri) {
        new AlertDialog.Builder(activity)
                .setTitle(R.string.settings_restore)
                .setMessage(R.string.settings_restore_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.settings_restore_confirm, (dialog, which) -> restore(uri))
                .show();
    }

    private void restore(Uri uri) {
        Context app = activity.getApplicationContext();
        AppExecutors executors = AppExecutors.getInstance();
        // The database thread: nothing else can write while the file is swapped.
        executors.io().execute(() -> {
            try {
                DatabaseBackup.restore(app, uri);
                executors.main().execute(() -> {
                    // A new process opens the restored file; every screen and cache starts fresh.
                    app.startActivity(Intent.makeRestartActivityTask(new ComponentName(app, MainActivity.class)));
                    Runtime.getRuntime().exit(0);
                });
            } catch (Exception error) {
                executors.main().execute(() ->
                        Toast.makeText(app, R.string.settings_restore_invalid, Toast.LENGTH_LONG).show());
            }
        });
    }
}

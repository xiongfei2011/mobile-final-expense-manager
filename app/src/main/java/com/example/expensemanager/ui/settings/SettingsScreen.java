package com.example.expensemanager.ui.settings;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.FileProvider;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.example.expensemanager.MainActivity;
import com.example.expensemanager.R;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.data.sync.CloudSync;
import com.example.expensemanager.ui.account.LoginActivity;
import com.example.expensemanager.ui.report.ReportExporter;
import com.example.expensemanager.util.AppExecutors;
import com.example.expensemanager.util.DateRanges;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.io.File;
import java.time.Instant;
import java.time.format.DateTimeFormatter;

/**
 * The Settings screen. Created once in MainActivity.onCreate; {@link #bind} runs each time its
 * layout is inflated and {@link #unbind} when it is removed, which stops following the signed-in account.
 */
public class SettingsScreen {
    private final AppCompatActivity activity;
    private final ActivityResultLauncher<String[]> pickBackup;
    @Nullable
    private FirebaseAuth.AuthStateListener accountListener;

    public SettingsScreen(AppCompatActivity activity) {
        this.activity = activity;
        // Registered here because a launcher must exist before the activity starts.
        pickBackup = activity.registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
            if (uri != null) {
                confirmRestore(uri);
            }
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
        if (accountListener != null) {
            FirebaseAuth.getInstance().removeAuthStateListener(accountListener);
            accountListener = null;
        }
    }

    public void bind(View root) {
        TextView accountStatus = root.findViewById(R.id.settings_account_status);
        Button accountAction = root.findViewById(R.id.settings_account_action);
        TextView syncStatus = root.findViewById(R.id.settings_sync_status);
        Button sync = root.findViewById(R.id.settings_sync);
        sync.setOnClickListener(v -> syncNow(syncStatus, sync));
        // Called at once with the current account, then after every sign-in and sign-out.
        accountListener = auth -> {
            FirebaseUser user = auth.getCurrentUser();
            showAccount(user, accountStatus, accountAction);
            syncStatus.setVisibility(user != null ? View.VISIBLE : View.GONE);
            sync.setVisibility(user != null ? View.VISIBLE : View.GONE);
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
            FirebaseAuth.getInstance().signOut();
            Toast.makeText(activity, R.string.settings_signed_out, Toast.LENGTH_SHORT).show();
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

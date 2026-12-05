package com.example.expensemanager.ui.settings;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ProcessLifecycleOwner;

import com.example.expensemanager.R;

import java.util.function.IntConsumer;

/**
 * Asks for fingerprint, face or the phone's screen lock when the app is opened or comes back
 * from the background, if the user turned the lock on. Works for every screen without each
 * activity having to know about it.
 */
public final class AppLock implements Application.ActivityLifecycleCallbacks, DefaultLifecycleObserver {
    /** Weak biometrics include most face unlock; the screen lock PIN/pattern is the fallback. */
    private static final int AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_WEAK
            | BiometricManager.Authenticators.DEVICE_CREDENTIAL;

    private static AppLock instance;

    private final Application app;
    private boolean locked;
    /** A prompt is open; leaving for the system's PIN screen must not lock the app again. */
    private boolean authenticating;
    @Nullable
    private FragmentActivity resumed;

    private AppLock(Application app) {
        this.app = app;
    }

    public static void install(Application app) {
        instance = new AppLock(app);
        instance.locked = AppSettings.isAppLockOn(app);
        app.registerActivityLifecycleCallbacks(instance);
        ProcessLifecycleOwner.get().getLifecycle().addObserver(instance);
    }

    /** True when the phone has a fingerprint, face or screen lock the prompt can use. */
    public static boolean isAvailable(Context context) {
        return BiometricManager.from(context).canAuthenticate(AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS;
    }

    /** Asks the user to prove it is them before a lock setting changes. */
    static void confirm(FragmentActivity activity, Runnable onSuccess, Runnable onFailure) {
        confirm(activity, R.string.settings_app_lock_confirm, onSuccess, onFailure);
    }

    /** Asks the user to prove it is them before something private is shown; {@code subtitleRes} says what. */
    public static void confirm(FragmentActivity activity, int subtitleRes, Runnable onSuccess, Runnable onFailure) {
        instance.authenticating = true;
        prompt(activity, subtitleRes, () -> {
            instance.authenticating = false;
            onSuccess.run();
        }, error -> {
            instance.authenticating = false;
            onFailure.run();
        });
    }

    /** Called when every screen of the app has left the foreground. */
    @Override
    public void onStop(@NonNull LifecycleOwner owner) {
        if (!authenticating) {
            locked = AppSettings.isAppLockOn(app);
        }
    }

    @Override
    public void onActivityStarted(@NonNull Activity activity) {
        // Hidden until unlocked, so nothing private shows behind the prompt or flashes before it.
        activity.getWindow().getDecorView().setVisibility(locked ? View.INVISIBLE : View.VISIBLE);
    }

    @Override
    public void onActivityResumed(@NonNull Activity activity) {
        if (activity instanceof FragmentActivity) {
            resumed = (FragmentActivity) activity;
            unlockIfNeeded();
        }
    }

    @Override
    public void onActivityPaused(@NonNull Activity activity) {
        if (resumed == activity) {
            resumed = null;
        }
    }

    private void unlockIfNeeded() {
        if (!locked || authenticating || resumed == null) {
            return;
        }
        FragmentActivity activity = resumed;
        if (!isAvailable(activity)) {
            // The screen lock was removed from the phone: the app cannot ask, so it must not lock the user out.
            unlock(activity);
            return;
        }
        authenticating = true;
        prompt(activity, R.string.app_lock_subtitle, () -> {
            authenticating = false;
            unlock(activity);
        }, error -> {
            authenticating = false;
            if (error == BiometricPrompt.ERROR_CANCELED) {
                unlockIfNeeded(); // closed by the system (e.g. rotation): ask again on the current screen
            } else {
                activity.finishAffinity(); // the user backed out: leave the app locked and closed
            }
        });
    }

    private void unlock(FragmentActivity activity) {
        locked = false;
        activity.getWindow().getDecorView().setVisibility(View.VISIBLE);
        if (resumed != null) {
            resumed.getWindow().getDecorView().setVisibility(View.VISIBLE);
        }
    }

    private static void prompt(FragmentActivity activity, int subtitleRes, Runnable onSuccess,
                               IntConsumer onError) {
        BiometricPrompt prompt = new BiometricPrompt(activity, ContextCompat.getMainExecutor(activity),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                        onSuccess.run();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence message) {
                        onError.accept(errorCode);
                    }
                });
        prompt.authenticate(new BiometricPrompt.PromptInfo.Builder()
                .setTitle(activity.getString(R.string.app_lock_title))
                .setSubtitle(activity.getString(subtitleRes))
                .setAllowedAuthenticators(AUTHENTICATORS)
                .build());
    }

    @Override
    public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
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
}

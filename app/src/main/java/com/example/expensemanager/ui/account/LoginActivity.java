package com.example.expensemanager.ui.account;

import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.os.BundleCompat;

import com.example.expensemanager.R;
import com.example.expensemanager.data.sync.CloudSync;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.FirebaseException;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;

import java.util.concurrent.TimeUnit;

public class LoginActivity extends AppCompatActivity {
    private static final String TAG = "LoginActivity";
    private static final String KEY_VERIFICATION_ID = "verification_id";
    private static final String KEY_RESEND_TOKEN = "resend_token";
    private static final String KEY_CODE_PHONE = "code_phone";

    private FirebaseAuth auth;
    private MaterialButtonToggleGroup mode;
    private TextInputLayout email;
    private TextInputLayout password;
    private TextInputLayout phone;
    private TextInputLayout code;
    private MaterialButton sendCode;
    private View verify;
    private View progress;
    private View[] buttons;

    @Nullable
    private String verificationId;
    @Nullable
    private PhoneAuthProvider.ForceResendingToken resendToken;
    @Nullable
    private String codePhone;
    @Nullable
    private String pendingPhone;

    private final FirebaseAuth.AuthStateListener onSignedIn = firebaseAuth -> {
        if (firebaseAuth.getCurrentUser() != null) {
            Toast.makeText(this, R.string.login_done, Toast.LENGTH_SHORT).show();
            CloudSync.syncNow(this, null);
            finish();
        }
    };

    private final PhoneAuthProvider.OnVerificationStateChangedCallbacks phoneCallbacks =
            new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                @Override
                public void onVerificationCompleted(@NonNull PhoneAuthCredential credential) {
                    signIn(credential);
                }

                @Override
                public void onVerificationFailed(@NonNull FirebaseException error) {
                    showError(error);
                }

                @Override
                public void onCodeSent(@NonNull String id, @NonNull PhoneAuthProvider.ForceResendingToken token) {
                    verificationId = id;
                    resendToken = token;
                    codePhone = pendingPhone;
                    setBusy(false);
                    showCodeEntry();
                    code.requestFocus();
                    Toast.makeText(LoginActivity.this, R.string.login_code_sent, Toast.LENGTH_SHORT).show();
                }
            };

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        auth = FirebaseAuth.getInstance();
        auth.useAppLanguage();

        mode = findViewById(R.id.login_mode);
        email = findViewById(R.id.login_email_layout);
        password = findViewById(R.id.login_password_layout);
        phone = findViewById(R.id.login_phone_layout);
        code = findViewById(R.id.login_code_layout);
        sendCode = findViewById(R.id.login_send_code);
        verify = findViewById(R.id.login_verify);
        progress = findViewById(R.id.login_progress);
        View signIn = findViewById(R.id.login_sign_in);
        View create = findViewById(R.id.login_create);
        View forgot = findViewById(R.id.login_forgot);
        buttons = new View[]{signIn, create, forgot, sendCode, verify,
                findViewById(R.id.login_mode_email), findViewById(R.id.login_mode_phone)};

        if (savedInstanceState != null) {
            verificationId = savedInstanceState.getString(KEY_VERIFICATION_ID);
            codePhone = savedInstanceState.getString(KEY_CODE_PHONE);
            resendToken = BundleCompat.getParcelable(savedInstanceState, KEY_RESEND_TOKEN,
                    PhoneAuthProvider.ForceResendingToken.class);
        }

        mode.addOnButtonCheckedListener((group, checkedId, isChecked) -> showMode());
        signIn.setOnClickListener(v -> withEmail(true));
        create.setOnClickListener(v -> withEmail(false));
        forgot.setOnClickListener(v -> resetPassword());
        sendCode.setOnClickListener(v -> sendCode());
        verify.setOnClickListener(v -> verifyCode());
        showMode();
        showCodeEntry();
    }

    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        showMode();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_VERIFICATION_ID, verificationId);
        outState.putString(KEY_CODE_PHONE, codePhone);
        outState.putParcelable(KEY_RESEND_TOKEN, resendToken);
    }

    @Override
    protected void onStart() {
        super.onStart();
        auth.addAuthStateListener(onSignedIn);
    }

    @Override
    protected void onStop() {
        auth.removeAuthStateListener(onSignedIn);
        super.onStop();
    }

    private void showMode() {
        boolean byPhone = mode.getCheckedButtonId() == R.id.login_mode_phone;
        findViewById(R.id.login_email_group).setVisibility(byPhone ? View.GONE : View.VISIBLE);
        findViewById(R.id.login_phone_group).setVisibility(byPhone ? View.VISIBLE : View.GONE);
    }

    private void showCodeEntry() {
        int visibility = verificationId != null ? View.VISIBLE : View.GONE;
        code.setVisibility(visibility);
        verify.setVisibility(visibility);
        sendCode.setText(verificationId != null ? R.string.login_resend_code : R.string.login_send_code);
    }

    private void withEmail(boolean existingAccount) {
        String address = text(email);
        String secret = String.valueOf(password.getEditText().getText());
        email.setError(Patterns.EMAIL_ADDRESS.matcher(address).matches() ? null : getString(R.string.login_error_email));
        password.setError(secret.isEmpty() ? getString(R.string.login_error_password_empty) : null);
        if (email.getError() != null || password.getError() != null) {
            return;
        }
        setBusy(true);
        (existingAccount ? auth.signInWithEmailAndPassword(address, secret)
                : auth.createUserWithEmailAndPassword(address, secret))
                .addOnFailureListener(this, this::showError);
    }

    private void resetPassword() {
        String address = text(email);
        email.setError(Patterns.EMAIL_ADDRESS.matcher(address).matches() ? null : getString(R.string.login_error_email));
        if (email.getError() != null) {
            return;
        }
        setBusy(true);
        auth.sendPasswordResetEmail(address)
                .addOnSuccessListener(this, done -> {
                    setBusy(false);
                    Toast.makeText(this, R.string.login_reset_sent, Toast.LENGTH_LONG).show();
                })
                .addOnFailureListener(this, this::showError);
    }

    private void sendCode() {
        pendingPhone = toE164(text(phone));
        phone.setError(pendingPhone == null ? getString(R.string.login_error_phone) : null);
        if (pendingPhone == null) {
            return;
        }
        setBusy(true);
        PhoneAuthOptions.Builder options = PhoneAuthOptions.newBuilder(auth)
                .setPhoneNumber(pendingPhone)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(this)
                .setCallbacks(phoneCallbacks);
        if (resendToken != null && pendingPhone.equals(codePhone)) {
            options.setForceResendingToken(resendToken);
        }
        PhoneAuthProvider.verifyPhoneNumber(options.build());
    }

    private void verifyCode() {
        String digits = text(code);
        code.setError(digits.length() == 6 ? null : getString(R.string.login_error_code));
        if (code.getError() == null && verificationId != null) {
            signIn(PhoneAuthProvider.getCredential(verificationId, digits));
        }
    }

    private void signIn(PhoneAuthCredential credential) {
        setBusy(true);
        auth.signInWithCredential(credential).addOnFailureListener(this, this::showError);
    }

    private void showError(Exception error) {
        Log.w(TAG, "Sign-in failed", error);
        setBusy(false);
        Toast.makeText(this, messageFor(error), Toast.LENGTH_LONG).show();
    }

    private void setBusy(boolean busy) {
        progress.setVisibility(busy ? View.VISIBLE : View.INVISIBLE);
        for (View button : buttons) {
            button.setEnabled(!busy);
        }
    }

    private static String text(TextInputLayout layout) {
        return String.valueOf(layout.getEditText().getText()).trim();
    }

    static int messageFor(Exception error) {
        if (error instanceof FirebaseAuthWeakPasswordException) {
            return R.string.login_error_weak_password;
        }
        if (error instanceof FirebaseAuthUserCollisionException) {
            return R.string.login_error_email_taken;
        }
        if (error instanceof FirebaseAuthInvalidUserException) {
            return R.string.login_error_no_account;
        }
        if (error instanceof FirebaseAuthInvalidCredentialsException) {
            switch (((FirebaseAuthException) error).getErrorCode()) {
                case "ERROR_INVALID_VERIFICATION_CODE":
                case "ERROR_SESSION_EXPIRED":
                    return R.string.login_error_wrong_code;
                case "ERROR_INVALID_PHONE_NUMBER":
                    return R.string.login_error_phone;
                case "ERROR_INVALID_EMAIL":
                    return R.string.login_error_email;
                default:
                    return R.string.login_error_credentials;
            }
        }
        if (error instanceof FirebaseTooManyRequestsException) {
            return R.string.login_error_too_many;
        }
        if (error instanceof FirebaseNetworkException) {
            return R.string.login_error_network;
        }
        if (error instanceof FirebaseAuthException
                && "ERROR_OPERATION_NOT_ALLOWED".equals(((FirebaseAuthException) error).getErrorCode())) {
            return R.string.login_error_not_enabled;
        }
        return R.string.login_error_generic;
    }

    @Nullable
    static String toE164(String input) {
        String number = input.replaceAll("[\\s.()-]", "");
        if (number.startsWith("0")) {
            number = "+84" + number.substring(1);
        } else if (number.startsWith("84")) {
            number = "+" + number;
        }
        number = number.replaceFirst("^\\+840", "+84");
        return number.matches("\\+\\d{8,15}") ? number : null;
    }
}

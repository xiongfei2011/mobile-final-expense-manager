package com.example.expensemanager.ui.reminder;

import android.content.Context;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.Nullable;

import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.ui.settings.AppSettings;
import com.example.expensemanager.util.AppExecutors;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class EmailReminder {
    static final String SCRIPT_URL =
            "https://script.google.com/macros/s/AKfycbyCdWfCGuug6F21YvsudTNl8_FWawK6W1Ca_FPTBW5JreLsNp3aWOc3ruFH2WjD1kh3/exec";
    public static final String NOT_VERIFIED = "email_not_verified";
    private static final String TAG = "EmailReminder";
    private static final int TIMEOUT_MS = 20_000;

    private EmailReminder() {
    }

    public static boolean isSetUp() {
        return !SCRIPT_URL.isEmpty();
    }

    static void sendIfOn(Context context, String subject, List<String> lines, Runnable done) {
        if (lines.isEmpty() || !AppSettings.isEmailReminderOn(context)) {
            done.run();
            return;
        }
        send(subject, lines, new RepositoryCallback<Void>() {
            @Override
            public void onSuccess(Void unused) {
                done.run();
            }

            @Override
            public void onError(Exception error) {
                Log.w(TAG, "Reminder mail not sent", error);
                done.run();
            }
        });
    }

    public static void send(String subject, List<String> lines, RepositoryCallback<Void> callback) {
        AppExecutors executors = AppExecutors.getInstance();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (!isSetUp() || user == null || TextUtils.isEmpty(user.getEmail())) {
            callback.onError(new IllegalStateException("Email reminders are not set up or nobody is signed in"));
            return;
        }
        user.getIdToken(false)
                .addOnSuccessListener(result -> executors.io().execute(() -> {
                    try {
                        post(body(result.getToken(), subject, lines));
                        executors.main().execute(() -> callback.onSuccess(null));
                    } catch (IOException | JSONException e) {
                        executors.main().execute(() -> callback.onError(e));
                    }
                }))
                .addOnFailureListener(callback::onError);
    }

    static String body(@Nullable String idToken, String subject, List<String> lines) throws JSONException {
        return new JSONObject()
                .put("idToken", idToken)
                .put("subject", subject)
                .put("lines", new JSONArray(lines))
                .toString();
    }

    private static void post(String json) throws IOException, JSONException {
        HttpURLConnection connection = (HttpURLConnection) new URL(SCRIPT_URL).openConnection();
        try {
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "text/plain; charset=utf-8");
            try (OutputStream out = connection.getOutputStream()) {
                out.write(json.getBytes(StandardCharsets.UTF_8));
            }
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                throw new IOException("HTTP " + connection.getResponseCode());
            }
            JSONObject answer;
            try (InputStream in = connection.getInputStream()) {
                answer = new JSONObject(readAll(in));
            }
            if (!answer.optBoolean("ok")) {
                throw new IOException(answer.optString("error", "unknown"));
            }
        } finally {
            connection.disconnect();
        }
    }

    private static String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        for (int n; (n = in.read(buffer)) > 0; ) {
            bytes.write(buffer, 0, n);
        }
        return bytes.toString(StandardCharsets.UTF_8.name());
    }
}

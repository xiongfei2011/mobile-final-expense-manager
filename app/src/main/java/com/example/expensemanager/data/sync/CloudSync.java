package com.example.expensemanager.data.sync;

import com.example.expensemanager.R;
import com.example.expensemanager.ExpenseApp;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.util.AppExecutors;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.Source;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public final class CloudSync {
    private static final String TAG = "CloudSync";
    static final String SYNCED_AT = "syncedAt";
    private static final String PREFS = "sync";
    private static final String OWNER = "owner";
    private static final int BATCH_LIMIT = 500;
    private static final long TIMEOUT_SECONDS = 60;
    private static final long PUSH_OVERLAP_MS = 60_000;

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private CloudSync() {
    }

    public static void syncNow(Context context, @Nullable RepositoryCallback<Integer> callback) {
        Context app = context.getApplicationContext();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        AppExecutors executors = AppExecutors.getInstance();
        if (user == null) {
            if (callback != null) {
                callback.onError(new IllegalStateException(ExpenseApp.text(R.string.err_not_signed_in)));
            }
            return;
        }
        EXECUTOR.execute(() -> {
            try {
                int pulled = run(app, user.getUid());
                if (callback != null) {
                    executors.main().execute(() -> callback.onSuccess(pulled));
                }
            } catch (Exception error) {
                Log.w(TAG, "Sync failed", error);
                if (callback != null) {
                    executors.main().execute(() -> callback.onError(error));
                }
            }
        });
    }

    public static void syncWheneverOnline(Context context) {
        Context app = context.getApplicationContext();
        app.getSystemService(ConnectivityManager.class).registerDefaultNetworkCallback(
                new ConnectivityManager.NetworkCallback() {
                    @Override
                    public void onAvailable(@NonNull Network network) {
                        syncNow(app, null);
                    }
                });
    }

    public static void signOut(Context context, RepositoryCallback<Void> callback) {
        Context app = context.getApplicationContext();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        AppExecutors executors = AppExecutors.getInstance();
        if (user == null) {
            callback.onSuccess(null);
            return;
        }
        EXECUTOR.execute(() -> {
            try {
                run(app, user.getUid());
                forgetLocalData(app);
                executors.main().execute(() -> {
                    FirebaseAuth.getInstance().signOut();
                    callback.onSuccess(null);
                });
            } catch (Exception error) {
                Log.w(TAG, "Sync before sign-out failed", error);
                executors.main().execute(() -> callback.onError(error));
            }
        });
    }

    public static long lastSyncedAt(Context context, String uid) {
        return prefs(context).getLong("last_" + uid, 0);
    }

    private static int run(Context context, String uid) throws Exception {
        SharedPreferences prefs = prefs(context);
        SyncStore store = new SyncStore(AppDatabase.getInstance(context));
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        DocumentReference home = firestore.collection("users").document(uid);
        String owner = prefs.getString(OWNER, null);
        if (owner != null && !owner.equals(uid)) {
            forgetLocalData(context);
        }
        prefs.edit().putString(OWNER, uid).apply();

        int pulled = 0;
        for (String table : SyncStore.TABLES) {
            String key = "pull_" + uid + "_" + table;
            Timestamp since = new Timestamp(prefs.getLong(key + "_s", 0), prefs.getInt(key + "_n", 0));
            QuerySnapshot snapshot = await(home.collection(table)
                    .whereGreaterThan(SYNCED_AT, since).get(Source.SERVER));
            List<Map<String, Object>> rows = new ArrayList<>();
            Timestamp newest = since;
            for (DocumentSnapshot doc : snapshot.getDocuments()) {
                rows.add(doc.getData());
                Timestamp syncedAt = doc.getTimestamp(SYNCED_AT);
                if (syncedAt != null && syncedAt.compareTo(newest) > 0) {
                    newest = syncedAt;
                }
            }
            pulled += store.applyAll(table, rows);
            prefs.edit().putLong(key + "_s", newest.getSeconds()).putInt(key + "_n", newest.getNanoseconds()).apply();
        }

        String pushKey = "push_" + uid;
        SyncStore.Changes changes = store.changedSince(prefs.getLong(pushKey, 0));
        WriteBatch batch = firestore.batch();
        int pending = 0;
        for (Map.Entry<String, List<Map<String, Object>>> table : changes.rows.entrySet()) {
            for (Map<String, Object> row : table.getValue()) {
                Map<String, Object> data = new HashMap<>(row);
                data.put(SYNCED_AT, FieldValue.serverTimestamp());
                batch.set(home.collection(table.getKey()).document((String) row.get("id")), data);
                if (++pending == BATCH_LIMIT) {
                    await(batch.commit());
                    batch = firestore.batch();
                    pending = 0;
                }
            }
        }
        if (pending > 0) {
            await(batch.commit());
        }
        prefs.edit()
                .putLong(pushKey, changes.readAt - PUSH_OVERLAP_MS)
                .putLong("last_" + uid, System.currentTimeMillis())
                .apply();
        return pulled;
    }

    private static void forgetLocalData(Context context) {
        new SyncStore(AppDatabase.getInstance(context)).deleteUserData();
        forgetSyncMarks(context);
        prefs(context).edit().remove(OWNER).apply();
    }

    public static boolean forgetSyncMarks(Context context) {
        SharedPreferences prefs = prefs(context);
        SharedPreferences.Editor editor = prefs.edit();
        for (String key : prefs.getAll().keySet()) {
            if (key.startsWith("pull_") || key.startsWith("push_")) {
                editor.remove(key);
            }
        }
        return editor.commit();
    }

    private static <T> T await(Task<T> task) throws Exception {
        return Tasks.await(task, TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}

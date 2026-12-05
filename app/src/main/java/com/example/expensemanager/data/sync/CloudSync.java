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

/**
 * Two-way sync of the signed-in user's data with Firestore, under {@code users/{uid}/{table}/{id}}.
 * First pulls what other devices changed, then pushes what changed here; when both changed a row,
 * the copy with the later {@code updatedAt} wins. Without an account nothing happens.
 */
public final class CloudSync {
    private static final String TAG = "CloudSync";
    /** Set by the server on every write, so pulls do not depend on the phones' clocks. */
    static final String SYNCED_AT = "syncedAt";
    private static final String PREFS = "sync";
    /** The account whose data is in the local database; unset while nobody has synced it. */
    private static final String OWNER = "owner";
    private static final int BATCH_LIMIT = 500; // Firestore's maximum writes per batch
    private static final long TIMEOUT_SECONDS = 60;
    /**
     * Some screens stamp updatedAt just before their write is queued; pushing again everything
     * from the last minute catches a row that was stamped earlier but saved after the last read.
     */
    private static final long PUSH_OVERLAP_MS = 60_000;

    // One sync at a time, off the database thread so network waits never hold up the screens.
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private CloudSync() {
    }

    /** Runs in the background; the callback, if any, is called on the main thread. */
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

    /**
     * Syncs now if the phone is online, then again each time it gets a network back, so what was
     * saved offline goes up without the user doing anything. Call once, when the app starts.
     */
    public static void syncWheneverOnline(Context context) {
        Context app = context.getApplicationContext();
        app.getSystemService(ConnectivityManager.class).registerDefaultNetworkCallback(
                new ConnectivityManager.NetworkCallback() {
                    @Override
                    public void onAvailable(@NonNull Network network) {
                        syncNow(app, null); // does nothing until someone signs in
                    }
                });
    }

    /**
     * Uploads what is left, then empties the phone so the next account to sign in starts clean;
     * only then signs out. On error nothing is deleted and the user is still signed in.
     */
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

    /** When the signed-in user last finished a sync on this phone, or 0. */
    public static long lastSyncedAt(Context context, String uid) {
        return prefs(context).getLong("last_" + uid, 0);
    }

    /** Returns how many rows changed on this phone. */
    private static int run(Context context, String uid) throws Exception {
        SharedPreferences prefs = prefs(context);
        SyncStore store = new SyncStore(AppDatabase.getInstance(context));
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        DocumentReference home = firestore.collection("users").document(uid);
        String owner = prefs.getString(OWNER, null);
        if (owner != null && !owner.equals(uid)) {
            // Another account's data (it signed out offline): never upload it into this account.
            forgetLocalData(context);
        }
        // Data saved before any account signed in goes up with the first one.
        prefs.edit().putString(OWNER, uid).apply();

        int pulled = 0;
        for (String table : SyncStore.TABLES) {
            // One mark per table: a later write to another table must not hide this one's.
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

    /** Empties the local database and every sync mark, so the next pull starts from the beginning. */
    private static void forgetLocalData(Context context) {
        new SyncStore(AppDatabase.getInstance(context)).deleteUserData();
        SharedPreferences prefs = prefs(context);
        SharedPreferences.Editor editor = prefs.edit().remove(OWNER);
        for (String key : prefs.getAll().keySet()) {
            if (key.startsWith("pull_") || key.startsWith("push_")) {
                editor.remove(key);
            }
        }
        editor.apply();
    }

    // A timeout, because an offline commit would otherwise wait for the network forever.
    private static <T> T await(Task<T> task) throws Exception {
        return Tasks.await(task, TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}

package com.example.expensemanager.data.shared;

import android.util.Log;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.util.DateRanges;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldPath;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.WriteBatch;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Shared budgets in Firestore: {@code sharedBudgets/{id}} with its {@code expenses}. The id is the
 * invite code. Who may read or change what is enforced by firestore.rules, not here.
 */
public final class SharedBudgetRepository {
    private static final String TAG = "SharedBudgets";
    static final String BUDGETS = "sharedBudgets";
    static final String EXPENSES = "expenses";

    private final FirebaseFirestore firestore;

    public SharedBudgetRepository() {
        this(FirebaseFirestore.getInstance());
    }

    SharedBudgetRepository(FirebaseFirestore firestore) {
        this.firestore = firestore;
    }

    /** What the screen shows: nobody signed in, an error, or the signed-in user's budgets. */
    public static final class Mine {
        public final boolean signedIn;
        public final List<SharedBudget> budgets;
        @Nullable
        public final Exception error;

        Mine(boolean signedIn, List<SharedBudget> budgets, @Nullable Exception error) {
            this.signedIn = signedIn;
            this.budgets = budgets;
            this.error = error;
        }
    }

    public static String currentMonth() {
        return YearMonth.now(DateRanges.ZONE).toString();
    }

    /** Live while observed; follows sign-in and sign-out. */
    public LiveData<Mine> observeMine() {
        return new MineLiveData();
    }

    /** Calls back with the new budget's invite code. */
    public void create(String name, long limitAmount, RepositoryCallback<String> callback) {
        FirebaseUser user = signedIn(callback);
        if (user == null) {
            return;
        }
        DocumentReference doc = budgets().document();
        Map<String, Object> data = new HashMap<>();
        data.put("name", name);
        data.put("limitAmount", limitAmount);
        data.put("ownerUid", user.getUid());
        data.put("memberUids", Collections.singletonList(user.getUid()));
        data.put("memberNames", Collections.singletonMap(user.getUid(), displayName(user)));
        data.put("spent", Collections.emptyMap());
        data.put("createdAt", FieldValue.serverTimestamp());
        report(doc.set(data), doc.getId(), callback);
    }

    public void join(String code, RepositoryCallback<Void> callback) {
        FirebaseUser user = signedIn(callback);
        if (user == null) {
            return;
        }
        String id = code.trim();
        if (id.isEmpty() || id.contains("/")) {
            callback.onError(new IllegalArgumentException("Mã không hợp lệ."));
            return;
        }
        // A wrong code fails with NOT_FOUND or PERMISSION_DENIED; the screen says the same for both.
        report(budgets().document(id).update(
                FieldPath.of("memberUids"), FieldValue.arrayUnion(user.getUid()),
                FieldPath.of("memberNames", user.getUid()), displayName(user)), null, callback);
    }

    public void leave(SharedBudget budget, RepositoryCallback<Void> callback) {
        FirebaseUser user = signedIn(callback);
        if (user == null) {
            return;
        }
        report(budgets().document(budget.id).update(
                FieldPath.of("memberUids"), FieldValue.arrayRemove(user.getUid()),
                FieldPath.of("memberNames", user.getUid()), FieldValue.delete()), null, callback);
    }

    /** Owner only: name and monthly limit. */
    public void update(SharedBudget budget, String name, long limitAmount, RepositoryCallback<Void> callback) {
        report(budgets().document(budget.id).update("name", name, "limitAmount", limitAmount), null, callback);
    }

    /** Owner only: the budget and all its spending. */
    public void delete(SharedBudget budget, RepositoryCallback<Void> callback) {
        DocumentReference doc = budgets().document(budget.id);
        Task<Void> deleted = doc.collection(EXPENSES).get().continueWithTask(read -> {
            // shortcut: one batch holds 500 writes; split it if a budget ever has more spendings.
            WriteBatch batch = firestore.batch();
            for (DocumentSnapshot expense : read.getResult().getDocuments()) {
                batch.delete(expense.getReference());
            }
            batch.delete(doc);
            return batch.commit();
        });
        report(deleted, null, callback);
    }

    /** Records spending in the current month and raises the month's total in the same write. */
    public void addExpense(SharedBudget budget, long amountVnd, @Nullable String note,
                           RepositoryCallback<Void> callback) {
        FirebaseUser user = signedIn(callback);
        if (user == null) {
            return;
        }
        String month = currentMonth();
        DocumentReference doc = budgets().document(budget.id);
        Map<String, Object> expense = new HashMap<>();
        expense.put("amountVnd", amountVnd);
        expense.put("note", note);
        expense.put("byUid", user.getUid());
        expense.put("byName", displayName(user));
        expense.put("date", System.currentTimeMillis());
        expense.put("month", month);
        WriteBatch batch = firestore.batch();
        batch.set(doc.collection(EXPENSES).document(), expense);
        batch.update(doc, FieldPath.of("spent", month), FieldValue.increment(amountVnd));
        report(batch.commit(), null, callback);
    }

    /** The spender or the owner removes a spending; the month's total goes down with it. */
    public void deleteExpense(SharedBudget budget, SharedExpense expense, RepositoryCallback<Void> callback) {
        DocumentReference doc = budgets().document(budget.id);
        WriteBatch batch = firestore.batch();
        batch.delete(doc.collection(EXPENSES).document(expense.id));
        batch.update(doc, FieldPath.of("spent", expense.month), FieldValue.increment(-expense.amountVnd));
        report(batch.commit(), null, callback);
    }

    /** This month's spending, newest first. */
    public void getExpenses(SharedBudget budget, RepositoryCallback<List<SharedExpense>> callback) {
        budgets().document(budget.id).collection(EXPENSES).whereEqualTo("month", budget.month).get()
                .addOnSuccessListener(snapshot -> {
                    List<SharedExpense> list = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        list.add(SharedExpense.from(doc));
                    }
                    // Sorted here: ordering in the query would need a composite index in the console.
                    list.sort(Comparator.comparingLong((SharedExpense e) -> e.date).reversed());
                    callback.onSuccess(list);
                })
                .addOnFailureListener(callback::onError);
    }

    @Nullable
    public static String currentUid() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user == null ? null : user.getUid();
    }

    private CollectionReference budgets() {
        return firestore.collection(BUDGETS);
    }

    @Nullable
    private static FirebaseUser signedIn(RepositoryCallback<?> callback) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            callback.onError(new IllegalStateException("Chưa đăng nhập."));
        }
        return user;
    }

    /** What the other members see: the profile name, else the email, else the phone number. */
    static String displayName(FirebaseUser user) {
        for (String candidate : new String[]{user.getDisplayName(), user.getEmail(), user.getPhoneNumber()}) {
            if (candidate != null && !candidate.isEmpty()) {
                return candidate;
            }
        }
        return user.getUid();
    }

    // Firestore calls these listeners on the main thread.
    private static <T> void report(Task<?> task, @Nullable T result, RepositoryCallback<T> callback) {
        task.addOnSuccessListener(ignored -> callback.onSuccess(result)).addOnFailureListener(callback::onError);
    }

    private final class MineLiveData extends LiveData<Mine> implements FirebaseAuth.AuthStateListener {
        @Nullable
        private ListenerRegistration registration;
        @Nullable
        private String uid;

        @Override
        protected void onActive() {
            FirebaseAuth.getInstance().addAuthStateListener(this); // calls back once right away
        }

        @Override
        protected void onInactive() {
            FirebaseAuth.getInstance().removeAuthStateListener(this);
            stopListening();
            uid = null;
        }

        @Override
        public void onAuthStateChanged(FirebaseAuth auth) {
            FirebaseUser user = auth.getCurrentUser();
            String next = user == null ? null : user.getUid();
            if (registration != null && Objects.equals(next, uid)) {
                return;
            }
            stopListening();
            uid = next;
            if (next == null) {
                setValue(new Mine(false, Collections.emptyList(), null));
                return;
            }
            registration = budgets().whereArrayContains("memberUids", next).addSnapshotListener((snapshot, error) -> {
                if (error != null) {
                    Log.w(TAG, "Listening failed", error);
                    setValue(new Mine(true, Collections.emptyList(), error));
                    return;
                }
                String month = currentMonth();
                List<SharedBudget> list = new ArrayList<>();
                for (DocumentSnapshot doc : snapshot.getDocuments()) {
                    list.add(SharedBudget.from(doc, month));
                }
                list.sort(Comparator.comparing((SharedBudget b) -> b.name, String.CASE_INSENSITIVE_ORDER));
                setValue(new Mine(true, list, null));
            });
        }

        private void stopListening() {
            if (registration != null) {
                registration.remove();
                registration = null;
            }
        }
    }
}

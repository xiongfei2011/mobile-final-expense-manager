package com.example.expensemanager.data.shared;

import com.example.expensemanager.R;
import com.example.expensemanager.ExpenseApp;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.example.expensemanager.data.repository.RepositoryCallback;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldPath;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * What shared budgets and groups have in common: documents with {@code memberUids} and
 * {@code memberNames}, joined with the document id as invite code. firestore.rules checks each step.
 */
final class Membership {
    private static final String TAG = "Membership";

    private Membership() {
    }

    static void join(CollectionReference collection, String code, RepositoryCallback<Void> callback) {
        FirebaseUser user = SharedBudgetRepository.signedIn(callback);
        if (user == null) {
            return;
        }
        String id = code.trim();
        if (id.isEmpty() || id.contains("/")) {
            callback.onError(new IllegalArgumentException(ExpenseApp.text(R.string.err_code_invalid)));
            return;
        }
        // A wrong code fails with NOT_FOUND or PERMISSION_DENIED; the screens say the same for both.
        SharedBudgetRepository.report(collection.document(id).update(
                FieldPath.of("memberUids"), FieldValue.arrayUnion(user.getUid()),
                FieldPath.of("memberNames", user.getUid()), SharedBudgetRepository.displayName(user)), null, callback);
    }

    static void leave(CollectionReference collection, String id, RepositoryCallback<Void> callback) {
        FirebaseUser user = SharedBudgetRepository.signedIn(callback);
        if (user == null) {
            return;
        }
        SharedBudgetRepository.report(collection.document(id).update(
                FieldPath.of("memberUids"), FieldValue.arrayRemove(user.getUid()),
                FieldPath.of("memberNames", user.getUid()), FieldValue.delete()), null, callback);
    }

    /** The signed-in user's documents in {@code collection}, live while observed; follows sign-in and sign-out. */
    static <T> LiveData<Mine<T>> observeMine(CollectionReference collection, Function<DocumentSnapshot, T> read,
                                             Comparator<T> order) {
        return new MineLiveData<>(collection, read, order);
    }

    private static final class MineLiveData<T> extends LiveData<Mine<T>> implements FirebaseAuth.AuthStateListener {
        private final CollectionReference collection;
        private final Function<DocumentSnapshot, T> read;
        private final Comparator<T> order;
        @Nullable
        private ListenerRegistration registration;
        @Nullable
        private String uid;

        MineLiveData(CollectionReference collection, Function<DocumentSnapshot, T> read, Comparator<T> order) {
            this.collection = collection;
            this.read = read;
            this.order = order;
        }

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
                setValue(new Mine<>(false, Collections.emptyList(), null));
                return;
            }
            registration = collection.whereArrayContains("memberUids", next).addSnapshotListener((snapshot, error) -> {
                if (error != null) {
                    Log.w(TAG, "Listening to " + collection.getPath() + " failed", error);
                    setValue(new Mine<>(true, Collections.emptyList(), error));
                    return;
                }
                List<T> list = new ArrayList<>();
                for (DocumentSnapshot doc : snapshot.getDocuments()) {
                    list.add(read.apply(doc));
                }
                list.sort(order);
                setValue(new Mine<>(true, list, null));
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

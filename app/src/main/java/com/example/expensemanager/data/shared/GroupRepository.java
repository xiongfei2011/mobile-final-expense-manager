package com.example.expensemanager.data.shared;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.example.expensemanager.data.repository.RepositoryCallback;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Groups in Firestore: {@code groups/{id}} with its {@code expenses}; the id is the invite code. Each
 * write of a spending moves the {@code balances} in the same batch, so the list needs no other read.
 * Who may do what is enforced by firestore.rules.
 */
public final class GroupRepository {
    static final String GROUPS = "groups";
    static final String EXPENSES = "expenses";

    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    public LiveData<Mine<Group>> observeMine() {
        return Membership.observeMine(groups(), Group::from,
                Comparator.comparing((Group g) -> g.name, String.CASE_INSENSITIVE_ORDER));
    }

    /** Calls back with the new group's invite code. */
    public void create(String name, RepositoryCallback<String> callback) {
        FirebaseUser user = SharedBudgetRepository.signedIn(callback);
        if (user == null) {
            return;
        }
        DocumentReference doc = groups().document();
        Map<String, Object> data = new HashMap<>();
        data.put("name", name);
        data.put("ownerUid", user.getUid());
        data.put("memberUids", Collections.singletonList(user.getUid()));
        data.put("memberNames", Collections.singletonMap(user.getUid(), SharedBudgetRepository.displayName(user)));
        data.put("balances", Collections.emptyMap());
        data.put("createdAt", FieldValue.serverTimestamp());
        SharedBudgetRepository.report(doc.set(data), doc.getId(), callback);
    }

    public void join(String code, RepositoryCallback<Void> callback) {
        Membership.join(groups(), code, callback);
    }

    /** Only with a balance of 0, so nobody is left owed (the rules check it too). */
    public void leave(Group group, RepositoryCallback<Void> callback) {
        Membership.leave(groups(), group.id, callback);
    }

    /** Owner only. */
    public void rename(Group group, String name, RepositoryCallback<Void> callback) {
        SharedBudgetRepository.report(groups().document(group.id).update("name", name), null, callback);
    }

    /** Owner only: the group and all its spending. */
    public void delete(Group group, RepositoryCallback<Void> callback) {
        DocumentReference doc = groups().document(group.id);
        Task<Void> deleted = doc.collection(EXPENSES).get().continueWithTask(read -> {
            // shortcut: one batch holds 500 writes; split it if a group ever has more spendings.
            WriteBatch batch = firestore.batch();
            for (DocumentSnapshot expense : read.getResult().getDocuments()) {
                batch.delete(expense.getReference());
            }
            batch.delete(doc);
            return batch.commit();
        });
        SharedBudgetRepository.report(deleted, null, callback);
    }

    /** {@code paidByUid} paid {@code amountVnd} for {@code splitUids}, shared equally. */
    public void addExpense(Group group, long amountVnd, @Nullable String note, String paidByUid,
                           List<String> splitUids, RepositoryCallback<Void> callback) {
        write(group, amountVnd, note, paidByUid, splitUids, false, callback);
    }

    /** Records that {@code transfer} was paid; the two balances move toward 0. */
    public void settle(Group group, GroupMath.Transfer transfer, RepositoryCallback<Void> callback) {
        write(group, transfer.amount, null, transfer.from, Collections.singletonList(transfer.to), true, callback);
    }

    /** The recorder or the owner removes a spending; the balances move back. */
    public void deleteExpense(Group group, GroupExpense expense, RepositoryCallback<Void> callback) {
        DocumentReference doc = groups().document(group.id);
        WriteBatch batch = firestore.batch();
        batch.delete(doc.collection(EXPENSES).document(expense.id));
        batch.update(doc, balanceUpdates(GroupMath.expenseChanges(expense.amountVnd, expense.paidByUid,
                expense.splitUids), -1));
        SharedBudgetRepository.report(batch.commit(), null, callback);
    }

    /** Every spending and settlement, newest first. */
    public void getExpenses(Group group, RepositoryCallback<List<GroupExpense>> callback) {
        groups().document(group.id).collection(EXPENSES).get()
                .addOnSuccessListener(snapshot -> {
                    List<GroupExpense> list = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        list.add(GroupExpense.from(doc));
                    }
                    list.sort(Comparator.comparingLong((GroupExpense e) -> e.date).reversed());
                    callback.onSuccess(list);
                })
                .addOnFailureListener(callback::onError);
    }

    private void write(Group group, long amountVnd, @Nullable String note, String paidByUid,
                       List<String> splitUids, boolean settlement, RepositoryCallback<Void> callback) {
        FirebaseUser user = SharedBudgetRepository.signedIn(callback);
        if (user == null) {
            return;
        }
        DocumentReference doc = groups().document(group.id);
        Map<String, Object> expense = new HashMap<>();
        expense.put("amountVnd", amountVnd);
        expense.put("note", note);
        expense.put("paidByUid", paidByUid);
        expense.put("paidByName", group.nameOf(paidByUid));
        // Stored in this order, so deleting it later recomputes the very same shares.
        expense.put("splitUids", splitUids);
        expense.put("settlement", settlement);
        expense.put("byUid", user.getUid());
        expense.put("date", System.currentTimeMillis());
        WriteBatch batch = firestore.batch();
        batch.set(doc.collection(EXPENSES).document(), expense);
        batch.update(doc, balanceUpdates(GroupMath.expenseChanges(amountVnd, paidByUid, splitUids), 1));
        SharedBudgetRepository.report(batch.commit(), null, callback);
    }

    /** One update of the group document for all balances; {@code sign} -1 undoes a spending. */
    private static Map<String, Object> balanceUpdates(Map<String, Long> changes, int sign) {
        Map<String, Object> updates = new HashMap<>();
        for (Map.Entry<String, Long> change : changes.entrySet()) {
            // Firebase uids are letters and digits only, so the dotted path is safe.
            updates.put("balances." + change.getKey(), FieldValue.increment(sign * change.getValue()));
        }
        return updates;
    }

    private CollectionReference groups() {
        return firestore.collection(GROUPS);
    }
}

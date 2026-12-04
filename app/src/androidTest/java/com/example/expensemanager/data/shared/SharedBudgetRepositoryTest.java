package com.example.expensemanager.data.shared;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.expensemanager.data.TestCallback;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Source;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

/**
 * Runs against the real Firestore with the account signed in on the phone, so it also checks
 * firestore.rules. Skipped when nobody is signed in. Cleans up after itself.
 */
@RunWith(AndroidJUnit4.class)
public class SharedBudgetRepositoryTest {
    private final SharedBudgetRepository repository = new SharedBudgetRepository();
    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    @Test
    public void createSpendListAndDelete() throws Exception {
        String me = SharedBudgetRepository.currentUid();
        assumeTrue("Sign in on the phone first", me != null);

        TestCallback<String> created = new TestCallback<>();
        repository.create("Test ngân sách chung", 1_000_000, created);
        String code = created.awaitSuccess();
        DocumentReference doc = firestore.collection(SharedBudgetRepository.BUDGETS).document(code);
        try {
            SharedBudget budget = read(doc);
            assertEquals("Test ngân sách chung", budget.name);
            assertTrue(budget.isOwner(me));
            assertTrue(budget.memberNames.containsKey(me));
            assertEquals(0, budget.spent);
            assertTrue("The list query passes the rules", Tasks.await(firestore.collection(SharedBudgetRepository.BUDGETS)
                    .whereArrayContains("memberUids", me).get(Source.SERVER), 30, TimeUnit.SECONDS)
                    .getDocuments().stream().anyMatch(d -> d.getId().equals(code)));

            TestCallback<Void> spent = new TestCallback<>();
            repository.addExpense(budget, 850_000, "Đi chợ", spent);
            spent.awaitSuccess();
            budget = read(doc);
            assertEquals(850_000, budget.spent);

            TestCallback<List<SharedExpense>> listed = new TestCallback<>();
            repository.getExpenses(budget, listed);
            List<SharedExpense> expenses = listed.awaitSuccess();
            assertEquals(1, expenses.size());
            assertEquals(me, expenses.get(0).byUid);
            assertEquals("Đi chợ", expenses.get(0).note);

            // The rules: the owner cannot hand the budget over or leave it, a wrong code joins nothing.
            assertDenied(doc.update("ownerUid", "someone-else"));
            TestCallback<Void> left = new TestCallback<>();
            repository.leave(budget, left);
            assertNotNull(left.awaitError());
            TestCallback<Void> joined = new TestCallback<>();
            repository.join("no-such-code", joined);
            assertNotNull(joined.awaitError());

            TestCallback<Void> removed = new TestCallback<>();
            repository.deleteExpense(budget, expenses.get(0), removed);
            removed.awaitSuccess();
            assertEquals(0, read(doc).spent);
        } finally {
            // Cleans up through the id alone, so a failed read above is the error the test reports.
            TestCallback<Void> deleted = new TestCallback<>();
            repository.delete(new SharedBudget(code, "", 0, me, Collections.emptyMap(), 0, ""), deleted);
            deleted.awaitSuccess();
        }
        TestCallback<Void> joinedDeleted = new TestCallback<>();
        repository.join(code, joinedDeleted);
        assertNotNull("The deleted budget's code no longer works", joinedDeleted.awaitError());
    }

    private static SharedBudget read(DocumentReference doc) throws Exception {
        DocumentSnapshot snapshot = Tasks.await(doc.get(Source.SERVER), 30, TimeUnit.SECONDS);
        return SharedBudget.from(snapshot, SharedBudgetRepository.currentMonth());
    }

    private static void assertDenied(com.google.android.gms.tasks.Task<?> task) throws Exception {
        try {
            Tasks.await(task, 30, TimeUnit.SECONDS);
            throw new AssertionError("Expected the rules to refuse this write");
        } catch (ExecutionException refused) {
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED,
                    ((FirebaseFirestoreException) refused.getCause()).getCode());
        }
    }
}

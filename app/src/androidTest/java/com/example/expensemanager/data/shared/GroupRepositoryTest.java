package com.example.expensemanager.data.shared;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.expensemanager.data.TestCallback;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Runs against the real Firestore with the account signed in on the phone, so it also checks
 * firestore.rules. One account can only split with itself; the sharing math is in GroupMathTest.
 * Skipped when nobody is signed in. Cleans up after itself.
 */
@RunWith(AndroidJUnit4.class)
public class GroupRepositoryTest {
    private final GroupRepository repository = new GroupRepository();
    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    @Test
    public void createSpendRefuseStrangersAndDelete() throws Exception {
        String me = SharedBudgetRepository.currentUid();
        assumeTrue("Sign in on the phone first", me != null);

        TestCallback<String> created = new TestCallback<>();
        repository.create("Test nhóm", created);
        String code = created.awaitSuccess();
        DocumentReference doc = firestore.collection(GroupRepository.GROUPS).document(code);
        try {
            Group group = read(doc);
            assertEquals("Test nhóm", group.name);
            assertTrue(group.isOwner(me));
            assertEquals(0, group.balanceOf(me));

            TestCallback<Void> spent = new TestCallback<>();
            repository.addExpense(group, 300_000, "Ăn tối", me, Collections.singletonList(me), spent);
            spent.awaitSuccess();
            group = read(doc);
            assertTrue("The balance was written", group.balances.containsKey(me));
            assertEquals(0, group.balanceOf(me));

            // The rules: nobody outside the group shares or pays, and the batch leaves the balances alone.
            TestCallback<Void> stranger = new TestCallback<>();
            repository.addExpense(group, 100_000, null, me, Arrays.asList(me, "stranger"), stranger);
            assertNotNull(stranger.awaitError());
            TestCallback<Void> strangerPays = new TestCallback<>();
            repository.addExpense(group, 100_000, null, "stranger", Collections.singletonList(me), strangerPays);
            assertNotNull(strangerPays.awaitError());
            assertEquals(Collections.singletonMap(me, 0L), read(doc).balances);

            TestCallback<Void> renamed = new TestCallback<>();
            repository.rename(group, "Đi Đà Lạt", renamed);
            renamed.awaitSuccess();
            assertEquals("Đi Đà Lạt", read(doc).name);
            TestCallback<Void> left = new TestCallback<>();
            repository.leave(group, left);
            assertNotNull("The owner cannot leave", left.awaitError());

            TestCallback<List<GroupExpense>> listed = new TestCallback<>();
            repository.getExpenses(group, listed);
            List<GroupExpense> expenses = listed.awaitSuccess();
            assertEquals(1, expenses.size());
            assertEquals(300_000, expenses.get(0).amountVnd);
            assertEquals(Collections.singletonList(me), expenses.get(0).splitUids);

            TestCallback<Void> removed = new TestCallback<>();
            repository.deleteExpense(group, expenses.get(0), removed);
            removed.awaitSuccess();
            assertEquals(0, read(doc).balanceOf(me));
        } finally {
            // Cleans up through the id alone, so a failed read above is the error the test reports.
            TestCallback<Void> deleted = new TestCallback<>();
            repository.delete(new Group(code, "", me, Collections.emptyMap(), Collections.emptyMap()), deleted);
            deleted.awaitSuccess();
        }
        TestCallback<Void> joinedDeleted = new TestCallback<>();
        repository.join(code, joinedDeleted);
        assertNotNull("The deleted group's code no longer works", joinedDeleted.awaitError());
    }

    private static Group read(DocumentReference doc) throws Exception {
        return Group.from(Tasks.await(doc.get(Source.SERVER), 30, TimeUnit.SECONDS));
    }
}

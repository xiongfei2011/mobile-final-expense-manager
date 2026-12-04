package com.example.expensemanager.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.Cursor;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.data.model.CategoryEntity;
import com.example.expensemanager.data.model.TagEntity;
import com.example.expensemanager.data.model.TransactionEntity;
import com.example.expensemanager.data.repository.CategoryRepository;
import com.example.expensemanager.data.repository.TagRepository;
import com.example.expensemanager.data.repository.TransactionRepository;
import com.example.expensemanager.data.sync.SyncStore;
import com.example.expensemanager.util.AppExecutors;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Two in-memory databases stand for two phones; the maps stand for the Firestore documents. */
@RunWith(AndroidJUnit4.class)
public class SyncStoreTest {
    private AppDatabase phoneA;
    private AppDatabase phoneB;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        phoneA = AppDatabase.configure(Room.inMemoryDatabaseBuilder(context, AppDatabase.class)).build();
        phoneB = AppDatabase.configure(Room.inMemoryDatabaseBuilder(context, AppDatabase.class)).build();
    }

    @After
    public void tearDown() {
        phoneA.close();
        phoneB.close();
    }

    @Test
    public void rowsOfOnePhoneArriveOnAnotherWithTheirTags() throws Exception {
        TransactionEntity lunch = addLunchWithTag(phoneA);

        SyncStore.Changes changes = new SyncStore(phoneA).changedSince(0);
        assertEquals("Default categories exist on every phone", 1, changes.rows.get("categories").size());
        Map<String, Object> sent = changes.rows.get("transactions").get(0);
        assertEquals(1, ((List<?>) sent.get(SyncStore.TAG_IDS)).size());

        SyncStore receiver = new SyncStore(phoneB);
        for (String table : SyncStore.TABLES) { // parents first, as CloudSync pulls them
            receiver.applyAll(table, changes.rows.get(table));
        }
        TransactionEntity arrived = phoneB.transactionDao().findById(lunch.id);
        assertNotNull(arrived);
        assertEquals(120_000, arrived.amountVnd);
        assertEquals(lunch.categoryId, arrived.categoryId);
        assertEquals(1, count(phoneB, "SELECT COUNT(*) FROM transaction_tags WHERE transactionId = ?", lunch.id));
        assertTrue("Nothing new after the last read",
                new SyncStore(phoneA).changedSince(changes.readAt).rows.get("transactions").isEmpty());
    }

    @Test
    public void theLaterEditWinsAndAnOlderCopyIsIgnored() throws Exception {
        TransactionEntity lunch = addLunchWithTag(phoneA);
        SyncStore store = new SyncStore(phoneA);
        Map<String, Object> remote = new HashMap<>(store.changedSince(0).rows.get("transactions").get(0));

        remote.put("amountVnd", 99_000L);
        remote.put("updatedAt", lunch.updatedAt - 1);
        assertEquals(0, store.applyAll("transactions", Collections.singletonList(remote)));
        assertEquals(120_000, phoneA.transactionDao().findById(lunch.id).amountVnd);

        remote.put("updatedAt", lunch.updatedAt + 1);
        remote.put("isDeleted", 1L);
        remote.put("aColumnFromANewerVersion", "ignored");
        remote.put(SyncStore.TAG_IDS, Collections.emptyList());
        assertEquals(1, store.applyAll("transactions", Collections.singletonList(remote)));
        TransactionEntity saved = phoneA.transactionDao().findById(lunch.id);
        assertEquals(99_000, saved.amountVnd);
        assertTrue("A deletion on another phone arrives too", saved.isDeleted);
        assertEquals(0, count(phoneA, "SELECT COUNT(*) FROM transaction_tags WHERE transactionId = ?", lunch.id));
    }

    @Test
    public void aTagDeletedElsewhereLeavesEveryTransaction() throws Exception {
        TransactionEntity lunch = addLunchWithTag(phoneA);
        SyncStore store = new SyncStore(phoneA);
        Map<String, Object> tag = new HashMap<>(store.changedSince(0).rows.get("tags").get(0));
        tag.put("isDeleted", 1L);
        tag.put("updatedAt", ((Number) tag.get("updatedAt")).longValue() + 1);

        store.applyAll("tags", Collections.singletonList(tag));

        assertEquals(0, count(phoneA, "SELECT COUNT(*) FROM transaction_tags WHERE transactionId = ?", lunch.id));
        assertFalse(phoneA.transactionDao().findById(lunch.id).isDeleted);
    }

    @Test
    public void detachingATagMarksTheTransactionChanged() throws Exception {
        TransactionEntity lunch = addLunchWithTag(phoneA);
        long before = new SyncStore(phoneA).changedSince(0).readAt;
        Thread.sleep(2);
        TagEntity tag = phoneA.tagDao().getAll(lunch.userId).get(0);
        TestCallback<Void> detached = new TestCallback<>();
        new TagRepository(phoneA, sameThread()).detach(lunch.id, tag.id, detached);
        detached.awaitSuccess();

        List<Map<String, Object>> changed = new SyncStore(phoneA).changedSince(before).rows.get("transactions");
        assertEquals(1, changed.size());
        assertTrue(((List<?>) changed.get(0).get(SyncStore.TAG_IDS)).isEmpty());
    }

    private TransactionEntity addLunchWithTag(AppDatabase db) throws InterruptedException {
        CategoryEntity food = new CategoryEntity();
        food.name = "Ăn ngoài";
        food.color = "#94A3B8";
        TestCallback<CategoryEntity> category = new TestCallback<>();
        new CategoryRepository(db, sameThread()).add(food, category);
        category.awaitSuccess();

        TestCallback<TagEntity> tag = new TestCallback<>();
        new TagRepository(db, sameThread()).add("công việc", tag);
        String tagId = tag.awaitSuccess().id;

        TransactionEntity lunch = new TransactionEntity();
        lunch.categoryId = food.id;
        lunch.amount = 120_000;
        lunch.date = System.currentTimeMillis();
        TestCallback<TransactionEntity> saved = new TestCallback<>();
        new TransactionRepository(db, sameThread()).add(lunch, Collections.singletonList(tagId), saved);
        return saved.awaitSuccess();
    }

    private static AppExecutors sameThread() {
        return new AppExecutors(Runnable::run, Runnable::run);
    }

    private static int count(AppDatabase db, String sql, String arg) {
        try (Cursor cursor = db.query(sql, new Object[]{arg})) {
            cursor.moveToFirst();
            return cursor.getInt(0);
        }
    }
}

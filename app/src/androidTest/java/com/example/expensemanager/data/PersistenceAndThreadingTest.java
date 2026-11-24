package com.example.expensemanager.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.data.model.TransactionEntity;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.data.repository.TransactionRepository;
import com.example.expensemanager.util.AppExecutors;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

@RunWith(AndroidJUnit4.class)
public class PersistenceAndThreadingTest {
    private static final String DB_NAME = "persistence-test.db";
    private static final long NOV_3 = 1_793_682_000_000L;

    private Context context;
    private ExecutorService io;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        context.deleteDatabase(DB_NAME);
        io = Executors.newSingleThreadExecutor();
    }

    @After
    public void tearDown() {
        io.shutdownNow();
        context.deleteDatabase(DB_NAME);
    }

    /** Closing and reopening the database file is what happens when the app restarts. */
    @Test
    public void dataSurvivesClosingAndReopeningTheDatabase() throws Exception {
        AppDatabase first = openFileDatabase();
        TestCallback<TransactionEntity> added = new TestCallback<>();
        new TransactionRepository(first, new AppExecutors(io, Runnable::run)).add(
                RepositoryTest.transaction(TransactionType.EXPENSE, "sys_food", 120_000, NOV_3), added);
        String id = added.awaitSuccess().id;
        first.close();

        AppDatabase reopened = openFileDatabase();
        try {
            TransactionEntity loaded = runOnIo(() -> reopened.transactionDao().findById(id));
            assertNotNull(loaded);
            assertEquals(120_000, loaded.amountVnd);
        } finally {
            reopened.close();
        }
    }

    /** Writes started from the UI thread run elsewhere, and the result comes back on the UI thread. */
    @Test
    public void repositoryWorksOffTheUiThreadAndAnswersOnIt() throws Exception {
        AppDatabase db = AppDatabase.configure(
                Room.inMemoryDatabaseBuilder(context, AppDatabase.class)).build();
        AtomicReference<Thread> workThread = new AtomicReference<>();
        AppExecutors executors = new AppExecutors(
                task -> io.execute(() -> {
                    workThread.set(Thread.currentThread());
                    task.run();
                }),
                new Handler(Looper.getMainLooper())::post);
        TransactionRepository repository = new TransactionRepository(db, executors);
        TestCallback<TransactionEntity> added = new TestCallback<>();

        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> repository.add(
                RepositoryTest.transaction(TransactionType.EXPENSE, "sys_food", 50_000, NOV_3), added));

        added.awaitSuccess();
        Thread mainThread = Looper.getMainLooper().getThread();
        assertNotSame(mainThread, workThread.get());
        assertSame(mainThread, added.callbackThread());
        db.close();
    }

    /** Room itself refuses database calls on the UI thread, so a mistake is caught at once. */
    @Test
    public void roomRejectsQueriesOnTheUiThread() {
        AppDatabase db = AppDatabase.configure(
                Room.inMemoryDatabaseBuilder(context, AppDatabase.class)).build();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            try {
                db.categoryDao().findById("sys_food");
            } catch (Throwable error) {
                failure.set(error);
            }
        });
        db.close();
        if (failure.get() == null) {
            fail("Room allowed a query on the UI thread");
        }
        assertTrue(failure.get() instanceof IllegalStateException);
    }

    private AppDatabase openFileDatabase() {
        return AppDatabase.configure(
                Room.databaseBuilder(context, AppDatabase.class, DB_NAME)).build();
    }

    private <T> T runOnIo(java.util.concurrent.Callable<T> work) throws Exception {
        return io.submit(work).get();
    }
}

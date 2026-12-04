package com.example.expensemanager.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.content.Context;

import androidx.room.Room;
import androidx.room.testing.MigrationTestHelper;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.data.local.Migrations;
import com.example.expensemanager.data.model.ExchangeRateEntity;
import com.example.expensemanager.data.model.TransactionEntity;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Collections;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Checks that data written with an old schema is still readable after the app upgrades.
 * When you add version N, add a test that creates version N−1, inserts rows with plain SQL,
 * runs the migrations and checks the rows (docs/database-migration.md).
 */
@RunWith(AndroidJUnit4.class)
public class MigrationTest {
    private static final String DB_NAME = "migration-test.db";

    @Rule
    public final MigrationTestHelper helper = new MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(), AppDatabase.class);

    @Test
    public void dataFromVersion1IsKeptByTheCurrentDatabase() throws Exception {
        try (SupportSQLiteDatabase v1 = helper.createDatabase(DB_NAME, 1)) {
            v1.execSQL("INSERT INTO categories (id, userId, name, type, icon, color, createdAt, updatedAt, isDeleted)"
                    + " VALUES ('sys_food', NULL, 'Ăn uống', 'EXPENSE', 'ic_category_food', '#F97316', 1, 1, 0)");
            v1.execSQL("INSERT INTO transactions (id, userId, categoryId, type, amount, currency, amountVnd,"
                    + " note, date, isHidden, createdAt, updatedAt, isDeleted)"
                    + " VALUES ('t1', 'local-user', 'sys_food', 'EXPENSE', 120000, 'VND', 120000,"
                    + " 'Ăn trưa', 1793682000000, 0, 1, 1, 0)");
        }

        // Runs every migration up to the current version and checks the result matches the schema.
        helper.runMigrationsAndValidate(DB_NAME, AppDatabase.VERSION, true, Migrations.ALL).close();

        // The app's real setup must open the upgraded file and read the old row.
        Context context = ApplicationProvider.getApplicationContext();
        AppDatabase db = AppDatabase.configure(
                Room.databaseBuilder(context, AppDatabase.class, DB_NAME)).build();
        ExecutorService io = Executors.newSingleThreadExecutor();
        try {
            TransactionEntity old = io.submit(() -> db.transactionDao().findById("t1")).get();
            assertNotNull(old);
            assertEquals(120_000, old.amountVnd);
            assertEquals("Ăn trưa", old.note);
        } finally {
            io.shutdownNow();
            db.close();
            context.deleteDatabase(DB_NAME);
        }
    }

    @Test
    public void migrate4To5AddsExchangeRatesTable() throws Exception {
        try (SupportSQLiteDatabase v4 = helper.createDatabase(DB_NAME, 4)) {
            v4.execSQL("INSERT INTO categories (id, userId, name, type, icon, color, createdAt, updatedAt, isDeleted)"
                    + " VALUES ('sys_food', NULL, 'Ăn uống', 'EXPENSE', 'ic_category_food', '#F97316', 1, 1, 0)");
            v4.execSQL("INSERT INTO transactions (id, userId, categoryId, type, amount, currency, amountVnd,"
                    + " note, date, isHidden, createdAt, updatedAt, isDeleted)"
                    + " VALUES ('t4', 'local-user', 'sys_food', 'EXPENSE', 2000, 'USD', 508000,"
                    + " 'Sách', 1793682000000, 0, 1, 1, 0)");
        }

        helper.runMigrationsAndValidate(DB_NAME, 5, true, Migrations.ALL).close();

        Context context = ApplicationProvider.getApplicationContext();
        AppDatabase db = AppDatabase.configure(
                Room.databaseBuilder(context, AppDatabase.class, DB_NAME)).build();
        ExecutorService io = Executors.newSingleThreadExecutor();
        try {
            TransactionEntity old = io.submit(() -> db.transactionDao().findById("t4")).get();
            assertNotNull(old);
            assertEquals("USD", old.currency);
            assertEquals(2000, old.amount);
            assertEquals(508_000, old.amountVnd);

            ExchangeRateEntity usd = new ExchangeRateEntity();
            usd.currency = "USD";
            usd.rateToVnd = "25400";
            usd.updatedAt = 12345L;
            io.submit(() -> db.exchangeRateDao().upsertAll(Collections.singletonList(usd))).get();
            ExchangeRateEntity loaded = io.submit(() -> db.exchangeRateDao().findByCurrency("USD")).get();
            assertNotNull(loaded);
            assertEquals("25400", loaded.rateToVnd);
        } finally {
            io.shutdownNow();
            db.close();
            context.deleteDatabase(DB_NAME);
        }
    }
}

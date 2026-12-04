package com.example.expensemanager.data.local;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.AutoMigration;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.expensemanager.data.model.BudgetEntity;
import com.example.expensemanager.data.model.CategoryEntity;
import com.example.expensemanager.data.model.DebtEntity;
import com.example.expensemanager.data.model.DebtPaymentEntity;
import com.example.expensemanager.data.model.ExchangeRateEntity;
import com.example.expensemanager.data.model.ReminderEntity;
import com.example.expensemanager.data.model.TagEntity;
import com.example.expensemanager.data.model.TransactionEntity;
import com.example.expensemanager.data.model.TransactionTagEntity;


@Database(
        entities = {CategoryEntity.class, TransactionEntity.class, BudgetEntity.class,
                TagEntity.class, TransactionTagEntity.class, DebtEntity.class, DebtPaymentEntity.class,
                ReminderEntity.class, ExchangeRateEntity.class},
        version = AppDatabase.VERSION,
        exportSchema = true,
        // Each version only adds tables: 2 tags and transaction_tags, 3 debts and debt_payments, 4 reminders, 5 exchange_rates.
        autoMigrations = {@AutoMigration(from = 1, to = 2), @AutoMigration(from = 2, to = 3),
                @AutoMigration(from = 3, to = 4), @AutoMigration(from = 4, to = 5)})
public abstract class AppDatabase extends RoomDatabase {
    public static final int VERSION = 5;
    public static final String NAME = "expense_manager.db";

    private static volatile AppDatabase instance;

    public abstract CategoryDao categoryDao();

    public abstract TransactionDao transactionDao();

    public abstract BudgetDao budgetDao();

    public abstract TagDao tagDao();

    public abstract ReportDao reportDao();

    public abstract DebtDao debtDao();

    public abstract ReminderDao reminderDao();

    public abstract ExchangeRateDao exchangeRateDao();

    public static AppDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = configure(Room.databaseBuilder(
                            context.getApplicationContext(), AppDatabase.class, NAME)).build();
                }
            }
        }
        return instance;
    }

    /**
     * Shared setup for the real database and for tests, so both get the same
     * default categories and migrations.
     */
    public static RoomDatabase.Builder<AppDatabase> configure(RoomDatabase.Builder<AppDatabase> builder) {
        return builder
                .addMigrations(Migrations.ALL)
                .addCallback(new RoomDatabase.Callback() {
                    @Override
                    public void onCreate(@NonNull SupportSQLiteDatabase db) {
                        DefaultCategories.insertAll(db, System.currentTimeMillis());
                    }
                });
    }
}

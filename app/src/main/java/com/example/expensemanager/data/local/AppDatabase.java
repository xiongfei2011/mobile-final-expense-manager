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
import com.example.expensemanager.data.model.TagEntity;
import com.example.expensemanager.data.model.TransactionEntity;
import com.example.expensemanager.data.model.TransactionTagEntity;


@Database(
        entities = {CategoryEntity.class, TransactionEntity.class, BudgetEntity.class,
                TagEntity.class, TransactionTagEntity.class},
        version = AppDatabase.VERSION,
        exportSchema = true,
        // Version 2 only adds the tags and transaction_tags tables.
        autoMigrations = {@AutoMigration(from = 1, to = 2)})
public abstract class AppDatabase extends RoomDatabase {
    public static final int VERSION = 2;
    public static final String NAME = "expense_manager.db";

    private static volatile AppDatabase instance;

    public abstract CategoryDao categoryDao();

    public abstract TransactionDao transactionDao();

    public abstract BudgetDao budgetDao();

    public abstract TagDao tagDao();

    public abstract ReportDao reportDao();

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

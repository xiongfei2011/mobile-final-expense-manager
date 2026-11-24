package com.example.expensemanager.data.local;

import androidx.room.migration.Migration;

/**
 * Every schema change gets one Migration here. See docs/database-migration.md.
 *
 * Example for a future version 2 that adds a column:
 * <pre>
 * static final Migration MIGRATION_1_2 = new Migration(1, 2) {
 *     &#64;Override
 *     public void migrate(&#64;NonNull SupportSQLiteDatabase db) {
 *         db.execSQL("ALTER TABLE transactions ADD COLUMN inputMethod TEXT NOT NULL DEFAULT 'MANUAL'");
 *     }
 * };
 * </pre>
 * Then add it to {@link #ALL} and raise {@code version} in {@link AppDatabase}.
 */
public final class Migrations {
    /** Version 1 is the first schema, so there is nothing to migrate yet. */
    public static final Migration[] ALL = {};

    private Migrations() {
    }
}

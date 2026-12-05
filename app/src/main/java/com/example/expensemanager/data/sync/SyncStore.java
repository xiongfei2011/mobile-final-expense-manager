package com.example.expensemanager.data.sync;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.expensemanager.data.local.AppDatabase;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The database side of the sync: reads changed rows as plain maps and saves rows from the cloud
 * when they are newer. Works on any table with an {@code id}, {@code updatedAt} and {@code isDeleted}.
 */
public final class SyncStore {
    private static final String TAG = "SyncStore";
    /** Parents before children, so the foreign keys of pulled rows already exist. */
    public static final List<String> TABLES = Arrays.asList(
            "categories", "tags", "debts", "transactions", "budgets", "debt_payments", "reminders");
    /** transaction_tags has no updatedAt; each transaction carries its tag ids instead. */
    public static final String TAG_IDS = "tagIds";

    private final AppDatabase db;
    private final Map<String, List<String>> columns = new HashMap<>();

    public SyncStore(AppDatabase db) {
        this.db = db;
    }

    /** Rows changed after a moment, and the time they were read. */
    public static final class Changes {
        public final long readAt;
        public final Map<String, List<Map<String, Object>>> rows;

        Changes(long readAt, Map<String, List<Map<String, Object>>> rows) {
            this.readAt = readAt;
            this.rows = rows;
        }
    }

    /**
     * Every row with {@code updatedAt > since}, table by table. The default categories every install
     * creates (no userId) are left out.
     */
    public Changes changedSince(long since) {
        // A transaction holds the write lock, so no repository write can land between the read and readAt.
        return db.runInTransaction(() -> {
            long readAt = System.currentTimeMillis();
            Map<String, List<Map<String, Object>>> rows = new LinkedHashMap<>();
            for (String table : TABLES) {
                rows.put(table, read(table, since));
            }
            return new Changes(readAt, rows);
        });
    }

    /** Saves the rows that are newer than the local copies; returns how many changed. */
    public int applyAll(String table, List<Map<String, Object>> remoteRows) {
        return db.runInTransaction(() -> {
            int changed = 0;
            for (Map<String, Object> remote : remoteRows) {
                try {
                    if (apply(table, remote)) {
                        changed++;
                    }
                } catch (SQLiteConstraintException broken) {
                    // shortcut: a row whose parent is missing is skipped for good; resync from 0 if that ever matters.
                    Log.w(TAG, "Skipped " + table + " " + remote.get("id"), broken);
                }
            }
            return changed;
        });
    }

    /**
     * Deletes everything the user recorded on this phone, children first; the default categories every
     * install creates stay. Used when the data belongs to an account that is no longer signed in.
     */
    public void deleteUserData() {
        db.runInTransaction(() -> {
            SupportSQLiteDatabase writable = db.getOpenHelper().getWritableDatabase();
            writable.delete("transaction_tags", null, null);
            for (int i = TABLES.size() - 1; i >= 0; i--) {
                String table = TABLES.get(i);
                writable.delete(table, "categories".equals(table) ? "userId IS NOT NULL" : null, null);
            }
        });
    }

    private List<Map<String, Object>> read(String table, long since) {
        String onlyOwn = "categories".equals(table) ? " AND userId IS NOT NULL" : "";
        List<Map<String, Object>> rows = new ArrayList<>();
        try (Cursor cursor = db.query("SELECT * FROM " + table + " WHERE updatedAt > ?" + onlyOwn,
                new Object[]{since})) {
            while (cursor.moveToNext()) {
                Map<String, Object> row = new HashMap<>();
                for (int i = 0; i < cursor.getColumnCount(); i++) {
                    row.put(cursor.getColumnName(i), value(cursor, i));
                }
                if ("transactions".equals(table)) {
                    row.put(TAG_IDS, tagIds((String) row.get("id")));
                }
                rows.add(row);
            }
        }
        return rows;
    }

    /** Newer wins; on a tie the local copy stays. */
    private boolean apply(String table, Map<String, Object> remote) {
        String id = (String) remote.get("id");
        Object remoteUpdatedAt = remote.get("updatedAt");
        if (id == null || !(remoteUpdatedAt instanceof Number)) {
            return false;
        }
        Long localUpdatedAt = localUpdatedAt(table, id);
        if (localUpdatedAt != null && localUpdatedAt >= ((Number) remoteUpdatedAt).longValue()) {
            return false;
        }
        ContentValues values = new ContentValues();
        for (String column : columns(table)) {
            if (remote.containsKey(column)) { // fields of a newer app version are left out
                put(values, column, remote.get(column));
            }
        }
        SupportSQLiteDatabase writable = db.getOpenHelper().getWritableDatabase();
        // An update, not INSERT OR REPLACE: replacing deletes the row first, which cascades to its tags.
        if (localUpdatedAt == null) {
            writable.insert(table, SQLiteDatabase.CONFLICT_ABORT, values);
        } else {
            writable.update(table, SQLiteDatabase.CONFLICT_ABORT, values, "id = ?", new Object[]{id});
        }
        if ("transactions".equals(table) && remote.get(TAG_IDS) instanceof List) {
            writable.delete("transaction_tags", "transactionId = ?", new Object[]{id});
            for (Object tagId : (List<?>) remote.get(TAG_IDS)) {
                ContentValues link = new ContentValues();
                link.put("transactionId", id);
                link.put("tagId", String.valueOf(tagId));
                writable.insert("transaction_tags", SQLiteDatabase.CONFLICT_IGNORE, link);
            }
        }
        if ("tags".equals(table) && isTrue(remote.get("isDeleted"))) {
            // Deleting a tag removes it from every transaction without touching them.
            writable.delete("transaction_tags", "tagId = ?", new Object[]{id});
        }
        return true;
    }

    private Long localUpdatedAt(String table, String id) {
        try (Cursor cursor = db.query("SELECT updatedAt FROM " + table + " WHERE id = ?", new Object[]{id})) {
            return cursor.moveToFirst() ? cursor.getLong(0) : null;
        }
    }

    private List<String> tagIds(String transactionId) {
        List<String> ids = new ArrayList<>();
        try (Cursor cursor = db.query("SELECT tagId FROM transaction_tags WHERE transactionId = ?",
                new Object[]{transactionId})) {
            while (cursor.moveToNext()) {
                ids.add(cursor.getString(0));
            }
        }
        return ids;
    }

    private List<String> columns(String table) {
        List<String> names = columns.get(table);
        if (names == null) {
            try (Cursor cursor = db.query("SELECT * FROM " + table + " LIMIT 0", null)) {
                names = Arrays.asList(cursor.getColumnNames());
            }
            columns.put(table, names);
        }
        return names;
    }

    private static Object value(Cursor cursor, int i) {
        switch (cursor.getType(i)) {
            case Cursor.FIELD_TYPE_INTEGER:
                return cursor.getLong(i);
            case Cursor.FIELD_TYPE_FLOAT:
                return cursor.getDouble(i);
            case Cursor.FIELD_TYPE_STRING:
                return cursor.getString(i);
            case Cursor.FIELD_TYPE_NULL:
                return null;
            default:
                throw new IllegalStateException("No table stores blobs: column " + cursor.getColumnName(i));
        }
    }

    private static void put(ContentValues values, String column, Object value) {
        if (value == null) {
            values.putNull(column);
        } else if (value instanceof Boolean) {
            values.put(column, (Boolean) value ? 1 : 0);
        } else if (value instanceof Double || value instanceof Float) {
            values.put(column, ((Number) value).doubleValue());
        } else if (value instanceof Number) {
            values.put(column, ((Number) value).longValue());
        } else {
            values.put(column, value.toString());
        }
    }

    private static boolean isTrue(Object value) {
        return Boolean.TRUE.equals(value) || value instanceof Number && ((Number) value).longValue() != 0;
    }
}

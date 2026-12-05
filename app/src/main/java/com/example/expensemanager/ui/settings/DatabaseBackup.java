package com.example.expensemanager.ui.settings;

import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.net.Uri;

import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.util.DateRanges;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;

/** Copies the whole database out to a file, and back in from a file the user picked. Call off the main thread. */
final class DatabaseBackup {
    private DatabaseBackup() {
    }

    /** A consistent copy of the database, recent changes still in the WAL file included. */
    static File export(Context context) {
        File dir = new File(context.getCacheDir(), "backups");
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        File file = new File(dir, "quan-ly-chi-tieu-" + LocalDate.now(DateRanges.ZONE) + ".db");
        //noinspection ResultOfMethodCallIgnored
        file.delete(); // VACUUM INTO refuses to overwrite.
        AppDatabase.getInstance(context).getOpenHelper().getWritableDatabase()
                .execSQL("VACUUM INTO " + DatabaseUtils.sqlEscapeString(file.getPath()));
        return file;
    }

    /**
     * Replaces the database with the picked file once it is known to be one of our backups.
     * The database is closed afterwards, so the app must restart.
     */
    static void restore(Context context, Uri uri) throws IOException {
        File copy = new File(context.getCacheDir(), "restore.db");
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) {
                throw new IOException("Cannot open " + uri);
            }
            Files.copy(in, copy.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        try {
            check(copy);
            // Closing the last connection also folds the WAL into the old file.
            AppDatabase.getInstance(context).close();
            File target = context.getDatabasePath(AppDatabase.NAME);
            // A rename on the same disk: the database is either the old file or the new one, never half of each.
            Files.move(copy.toPath(), target.toPath(),
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            // Left behind, an old WAL would be replayed over the restored file.
            Files.deleteIfExists(new File(target.getPath() + "-wal").toPath());
            Files.deleteIfExists(new File(target.getPath() + "-shm").toPath());
        } finally {
            //noinspection ResultOfMethodCallIgnored
            copy.delete();
        }
    }

    /** An older version is fine (Room migrates it on open); a newer one or any other file is not. */
    static void check(File file) throws IOException {
        try (SQLiteDatabase db = SQLiteDatabase.openDatabase(file.getPath(), null, SQLiteDatabase.OPEN_READONLY);
             Cursor tables = db.rawQuery("SELECT name FROM sqlite_master WHERE type = 'table'"
                     + " AND name IN ('room_master_table', 'transactions', 'categories')", null)) {
            int version = db.getVersion();
            if (tables.getCount() != 3 || version < 1 || version > AppDatabase.VERSION) {
                throw new IOException("Not a backup of this app, version " + version);
            }
        } catch (SQLiteException notSqlite) {
            throw new IOException(notSqlite);
        }
    }
}

package com.example.expensemanager.ui.settings;

import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.net.Uri;

import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.data.sync.CloudSync;
import com.example.expensemanager.util.DateRanges;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;

final class DatabaseBackup {
    private DatabaseBackup() {
    }

    static File export(Context context) {
        File dir = new File(context.getCacheDir(), "backups");
        dir.mkdirs();
        File file = new File(dir, "quan-ly-chi-tieu-" + LocalDate.now(DateRanges.ZONE) + ".db");
        file.delete();
        AppDatabase.getInstance(context).getOpenHelper().getWritableDatabase()
                .execSQL("VACUUM INTO " + DatabaseUtils.sqlEscapeString(file.getPath()));
        return file;
    }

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
            AppDatabase.getInstance(context).close();
            File target = context.getDatabasePath(AppDatabase.NAME);
            Files.move(copy.toPath(), target.toPath(),
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            Files.deleteIfExists(new File(target.getPath() + "-wal").toPath());
            Files.deleteIfExists(new File(target.getPath() + "-shm").toPath());
            CloudSync.forgetSyncMarks(context);
        } finally {
            copy.delete();
        }
    }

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

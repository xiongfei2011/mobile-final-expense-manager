package com.example.expensemanager.ui.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.expensemanager.data.local.AppDatabase;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** Only reads the app's database: the export goes to the cache and restore() is never called. */
@RunWith(AndroidJUnit4.class)
public class DatabaseBackupTest {
    private final Context context = ApplicationProvider.getApplicationContext();

    @Test
    public void anExportedBackupPassesTheRestoreCheck() throws Exception {
        File backup = DatabaseBackup.export(context);
        try {
            assertTrue(backup.length() > 0);
            DatabaseBackup.check(backup); // throws when the version or tables are missing
            try (SQLiteDatabase copy = SQLiteDatabase.openDatabase(backup.getPath(), null, SQLiteDatabase.OPEN_READONLY)) {
                assertEquals("VACUUM INTO keeps the schema version", AppDatabase.VERSION, copy.getVersion());
            }
        } finally {
            //noinspection ResultOfMethodCallIgnored
            backup.delete();
        }
    }

    @Test
    public void otherFilesAndNewerVersionsAreRefused() throws Exception {
        File text = new File(context.getCacheDir(), "not-a-backup.db");
        Files.write(text.toPath(), "hello".getBytes(StandardCharsets.UTF_8));
        assertThrows(IOException.class, () -> DatabaseBackup.check(text));

        File newer = DatabaseBackup.export(context);
        try (SQLiteDatabase db = SQLiteDatabase.openDatabase(newer.getPath(), null, SQLiteDatabase.OPEN_READWRITE)) {
            db.setVersion(AppDatabase.VERSION + 1);
        }
        assertThrows(IOException.class, () -> DatabaseBackup.check(newer));
        //noinspection ResultOfMethodCallIgnored
        text.delete();
        //noinspection ResultOfMethodCallIgnored
        newer.delete();
    }
}

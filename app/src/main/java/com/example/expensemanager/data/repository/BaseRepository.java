package com.example.expensemanager.data.repository;

import androidx.annotation.Nullable;

import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.util.AppExecutors;

import java.util.UUID;
import java.util.concurrent.Callable;

abstract class BaseRepository {
    protected final AppDatabase db;
    private final AppExecutors executors;

    BaseRepository(AppDatabase db, AppExecutors executors) {
        this.db = db;
        this.executors = executors;
    }

    protected <T> void runInBackground(Callable<T> work, @Nullable RepositoryCallback<T> callback) {
        executors.io().execute(() -> {
            try {
                // One SQLite transaction: either every change in work is saved or none is.
                T result = db.runInTransaction(work);
                if (callback != null) {
                    executors.main().execute(() -> callback.onSuccess(result));
                }
            } catch (Exception error) {
                if (callback != null) {
                    executors.main().execute(() -> callback.onError(error));
                }
            }
        });
    }

    protected static String newId() {
        return UUID.randomUUID().toString();
    }

    protected static long now() {
        return System.currentTimeMillis();
    }

    protected static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
}

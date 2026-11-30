package com.example.expensemanager.util;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Threads used by the repositories: {@link #io()} runs database work off the UI thread,
 * {@link #main()} delivers results back to the UI thread.
 */
public final class AppExecutors {
    private static volatile AppExecutors instance;

    private final Executor io;
    private final Executor main;

    public AppExecutors(Executor io, Executor main) {
        this.io = io;
        this.main = main;
    }

    public static AppExecutors getInstance() {
        if (instance == null) {
            synchronized (AppExecutors.class) {
                if (instance == null) {
                    // One database thread keeps writes in the order they were requested.
                    Handler handler = new Handler(Looper.getMainLooper());
                    instance = new AppExecutors(Executors.newSingleThreadExecutor(), handler::post);
                }
            }
        }
        return instance;
    }

    public Executor io() {
        return io;
    }

    public Executor main() {
        return main;
    }
}

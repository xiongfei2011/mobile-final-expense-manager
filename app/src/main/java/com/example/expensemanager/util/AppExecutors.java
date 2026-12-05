package com.example.expensemanager.util;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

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

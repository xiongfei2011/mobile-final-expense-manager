package com.example.expensemanager.data;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import com.example.expensemanager.data.repository.RepositoryCallback;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Captures a repository result so a test can wait for it and check it. */
public final class TestCallback<T> implements RepositoryCallback<T> {
    private final CountDownLatch done = new CountDownLatch(1);
    private volatile T result;
    private volatile Exception error;
    private volatile Thread callbackThread;

    @Override
    public void onSuccess(T value) {
        result = value;
        callbackThread = Thread.currentThread();
        done.countDown();
    }

    @Override
    public void onError(Exception failure) {
        error = failure;
        callbackThread = Thread.currentThread();
        done.countDown();
    }

    public T awaitSuccess() throws InterruptedException {
        await();
        if (error != null) {
            throw new AssertionError("Expected success but got: " + error.getMessage(), error);
        }
        return result;
    }

    public Exception awaitError() throws InterruptedException {
        await();
        assertNull("Expected an error", result);
        assertNotNull("Expected an error", error);
        return error;
    }

    public Thread callbackThread() {
        return callbackThread;
    }

    private void await() throws InterruptedException {
        if (!done.await(5, TimeUnit.SECONDS)) {
            throw new AssertionError("Repository callback was not called");
        }
    }
}

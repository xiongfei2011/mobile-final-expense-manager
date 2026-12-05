package com.example.expensemanager.data.repository;

public interface RepositoryCallback<T> {
    void onSuccess(T result);

    void onError(Exception error);
}

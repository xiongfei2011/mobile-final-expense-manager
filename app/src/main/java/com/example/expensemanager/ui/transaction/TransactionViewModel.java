package com.example.expensemanager.ui.transaction;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.expensemanager.data.model.ExchangeRateEntity;
import com.example.expensemanager.data.model.TransactionEntity;
import com.example.expensemanager.data.model.TransactionWithDetails;
import com.example.expensemanager.data.repository.ExchangeRateRepository;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.data.repository.TransactionRepository;

import java.util.List;

public class TransactionViewModel extends AndroidViewModel {
    private final TransactionRepository repository;
    private final ExchangeRateRepository exchangeRateRepository;
    private final MutableLiveData<String> tagFilter = new MutableLiveData<>(null);
    private final LiveData<List<TransactionWithDetails>> displayedTransactions;

    public TransactionViewModel(@NonNull Application application) {
        super(application);
        repository = TransactionRepository.getInstance(application);
        exchangeRateRepository = ExchangeRateRepository.getInstance(application);
        displayedTransactions = Transformations.switchMap(tagFilter, repository::observeWithDetails);
    }

    public LiveData<List<ExchangeRateEntity>> observeExchangeRates() {
        return exchangeRateRepository.observeAll();
    }

    public void refreshExchangeRates(RepositoryCallback<Long> callback) {
        exchangeRateRepository.refreshNow(callback);
    }

    /** A null tag shows every transaction. */
    public void filterByTag(@Nullable String tagId) {
        tagFilter.setValue(tagId);
    }

    @Nullable
    public String getTagFilter() {
        return tagFilter.getValue();
    }

    public LiveData<List<TransactionWithDetails>> getDisplayedTransactions() {
        return displayedTransactions;
    }

    public void saveTransaction(TransactionEntity transaction, List<String> tagIds,
                                RepositoryCallback<TransactionEntity> callback) {
        repository.add(transaction, tagIds, callback);
    }
}

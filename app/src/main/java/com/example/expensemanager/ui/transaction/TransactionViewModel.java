package com.example.expensemanager.ui.transaction;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import com.example.expensemanager.data.local.entity.Transaction;
import com.example.expensemanager.data.local.entity.TransactionWithDetails;
import com.example.expensemanager.data.repository.TransactionRepository;
import java.util.List;

public class TransactionViewModel extends AndroidViewModel {
    private final TransactionRepository repository;
    private final MutableLiveData<Long> selectedTagFilterId = new MutableLiveData<>(null);
    private final LiveData<List<TransactionWithDetails>> displayedTransactions;

    public TransactionViewModel(@NonNull Application application) {
        super(application);
        repository = new TransactionRepository(application);
        displayedTransactions = Transformations.switchMap(selectedTagFilterId, tagId -> {
            if (tagId == null || tagId <= 0) {
                return repository.getAllTransactions();
            } else {
                return repository.getTransactionsByTag(tagId);
            }
        });
    }

    public void filterByTag(Long tagId) {
        selectedTagFilterId.setValue(tagId);
    }

    public LiveData<List<TransactionWithDetails>> getDisplayedTransactions() {
        return displayedTransactions;
    }

    public void saveTransaction(double amount, String note, long categoryId, String type, List<Long> tagIds, Runnable onSuccess) {
        Transaction tx = new Transaction(amount, note, System.currentTimeMillis(), categoryId, type);
        repository.insertTransactionWithTags(tx, tagIds, onSuccess);
    }
}
package com.example.expensemanager.ui.transaction;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.expensemanager.data.local.entity.Transaction;
import com.example.expensemanager.data.local.entity.TransactionWithDetails;
import com.example.expensemanager.data.repository.TransactionRepository;
import com.example.expensemanager.util.DateRanges;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

/**
 * ViewModel for listing, filtering, sorting, inspecting, editing, and deleting transactions.
 */
public class TransactionViewModel extends AndroidViewModel {

    public static final class TransactionUiModel {
        @NonNull
        public final List<TransactionWithDetails> items;
        @NonNull
        public final TransactionSummary summary;
        public final boolean hasAnyTransactionsInDb;
        @NonNull
        public final TransactionFilterState filterState;

        public TransactionUiModel(
                @NonNull List<TransactionWithDetails> items,
                @NonNull TransactionSummary summary,
                boolean hasAnyTransactionsInDb,
                @NonNull TransactionFilterState filterState) {
            this.items = items;
            this.summary = summary;
            this.hasAnyTransactionsInDb = hasAnyTransactionsInDb;
            this.filterState = filterState;
        }
    }

    private final TransactionRepository repository;
    private final LiveData<List<TransactionWithDetails>> allTransactionsSource;
    private final MutableLiveData<TransactionFilterState> filterStateLiveData =
            new MutableLiveData<>(new TransactionFilterState());
    private final MediatorLiveData<TransactionUiModel> uiModel = new MediatorLiveData<>();

    @Nullable
    private List<TransactionWithDetails> latestSourceTransactions;

    public TransactionViewModel(@NonNull Application application) {
        super(application);
        repository = new TransactionRepository(application);
        allTransactionsSource = repository.getAllTransactions();

        uiModel.addSource(allTransactionsSource, transactions -> {
            latestSourceTransactions = transactions;
            recomputeUiModel();
        });
        uiModel.addSource(filterStateLiveData, state -> recomputeUiModel());
    }

    private void recomputeUiModel() {
        List<TransactionWithDetails> source = latestSourceTransactions;
        if (source == null) {
            return;
        }
        TransactionFilterState state = getCurrentFilterState();
        LocalDate today = LocalDate.now(DateRanges.ZONE);
        List<TransactionWithDetails> filtered = TransactionListProcessor.filterAndSort(source, state, today);
        TransactionSummary summary = TransactionListProcessor.computeSummary(filtered);
        boolean hasAny = !source.isEmpty();
        uiModel.setValue(new TransactionUiModel(filtered, summary, hasAny, state));
    }

    @NonNull
    public TransactionFilterState getCurrentFilterState() {
        TransactionFilterState state = filterStateLiveData.getValue();
        return state != null ? state : new TransactionFilterState();
    }

    public LiveData<TransactionUiModel> getUiModel() {
        return uiModel;
    }

    public LiveData<List<TransactionWithDetails>> getDisplayedTransactions() {
        return Transformations.map(uiModel, model ->
                model != null ? model.items : Collections.emptyList());
    }

    public LiveData<TransactionWithDetails> getTransactionById(long id) {
        return repository.getTransactionById(id);
    }

    public void setSearchQuery(@Nullable String query) {
        String safeQuery = query == null ? "" : query;
        TransactionFilterState current = getCurrentFilterState();
        if (!safeQuery.equals(current.searchQuery)) {
            filterStateLiveData.setValue(current.withSearchQuery(safeQuery));
        }
    }

    public void filterByTag(@Nullable Long tagId) {
        TransactionFilterState current = getCurrentFilterState();
        filterStateLiveData.setValue(current.withTagId(tagId));
    }

    public void applyDialogFilters(
            @NonNull TransactionFilterState.DateFilterOption dateOption,
            @Nullable Long customFromMillis,
            @Nullable Long customToMillis,
            @Nullable String typeFilter,
            @Nullable Long categoryIdFilter) {
        TransactionFilterState current = getCurrentFilterState();
        filterStateLiveData.setValue(current.withDialogFilters(
                dateOption, customFromMillis, customToMillis, typeFilter, categoryIdFilter));
    }

    public void toggleSortOrder() {
        TransactionFilterState current = getCurrentFilterState();
        TransactionFilterState.SortOrder next =
                current.sortOrder == TransactionFilterState.SortOrder.NEWEST_FIRST
                        ? TransactionFilterState.SortOrder.OLDEST_FIRST
                        : TransactionFilterState.SortOrder.NEWEST_FIRST;
        filterStateLiveData.setValue(current.withSortOrder(next));
    }

    public void clearFilters() {
        filterStateLiveData.setValue(getCurrentFilterState().resetFilters());
    }

    public void saveTransaction(
            double amount,
            String note,
            long categoryId,
            String type,
            long timestamp,
            List<Long> tagIds,
            Runnable onSuccess) {
        Transaction tx = new Transaction(amount, note, timestamp, categoryId, type);
        repository.insertTransactionWithTags(tx, tagIds, onSuccess);
    }

    public void updateTransaction(
            long transactionId,
            double amount,
            String note,
            long categoryId,
            String type,
            long timestamp,
            List<Long> tagIds,
            Runnable onSuccess) {
        Transaction tx = new Transaction(amount, note, timestamp, categoryId, type);
        tx.id = transactionId;
        repository.updateTransactionWithTags(tx, tagIds, onSuccess);
    }

    public void deleteTransaction(long transactionId, Runnable onSuccess) {
        repository.deleteTransaction(transactionId, onSuccess);
    }
}

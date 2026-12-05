package com.example.expensemanager.ui.transaction;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.expensemanager.data.model.CategoryEntity;
import com.example.expensemanager.data.model.ExchangeRateEntity;
import com.example.expensemanager.data.model.TransactionEntity;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.data.model.TransactionWithDetails;
import com.example.expensemanager.data.repository.CategoryRepository;
import com.example.expensemanager.data.repository.ExchangeRateRepository;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.data.repository.TransactionRepository;
import com.example.expensemanager.util.DateRanges;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class TransactionViewModel extends AndroidViewModel {
    private final TransactionRepository repository;
    private final ExchangeRateRepository exchangeRateRepository;
    private final LiveData<List<TransactionWithDetails>> allTransactions;
    private final MutableLiveData<Boolean> showHidden = new MutableLiveData<>(false);
    private final MutableLiveData<TransactionFilterState> filterState =
            new MutableLiveData<>(new TransactionFilterState());
    private final MediatorLiveData<List<TransactionWithDetails>> displayedTransactions = new MediatorLiveData<>();
    private final MediatorLiveData<List<CategoryEntity>> allCategories = new MediatorLiveData<>();

    public TransactionViewModel(@NonNull Application application) {
        super(application);
        repository = TransactionRepository.getInstance(application);
        exchangeRateRepository = ExchangeRateRepository.getInstance(application);
        allTransactions = Transformations.switchMap(showHidden, show -> show
                ? repository.observeAllWithDetails() : repository.observeWithDetails(null));
        displayedTransactions.addSource(allTransactions, list -> refilter());
        displayedTransactions.addSource(filterState, state -> refilter());

        CategoryRepository categories = CategoryRepository.getInstance(application);
        LiveData<List<CategoryEntity>> expense = categories.observeByType(TransactionType.EXPENSE);
        LiveData<List<CategoryEntity>> income = categories.observeByType(TransactionType.INCOME);
        allCategories.addSource(expense, list -> allCategories.setValue(join(expense, income)));
        allCategories.addSource(income, list -> allCategories.setValue(join(expense, income)));
    }

    private void refilter() {
        if (allTransactions.getValue() == null) {
            return; // not loaded yet: no empty-state flash
        }
        displayedTransactions.setValue(TransactionListProcessor.filterAndSort(
                allTransactions.getValue(), getCurrentFilterState(), LocalDate.now(DateRanges.ZONE)));
    }

    private static List<CategoryEntity> join(LiveData<List<CategoryEntity>> first,
                                             LiveData<List<CategoryEntity>> second) {
        List<CategoryEntity> all = new ArrayList<>();
        if (first.getValue() != null) all.addAll(first.getValue());
        if (second.getValue() != null) all.addAll(second.getValue());
        return all;
    }

    public LiveData<List<ExchangeRateEntity>> observeExchangeRates() {
        return exchangeRateRepository.observeAll();
    }

    public void refreshExchangeRates(RepositoryCallback<Long> callback) {
        exchangeRateRepository.refreshNow(callback);
    }

    /** Expense categories first, then income ones. */
    public LiveData<List<CategoryEntity>> getAllCategories() {
        return allCategories;
    }

    /** The visible transactions after search, filters and sort. */
    public LiveData<List<TransactionWithDetails>> getDisplayedTransactions() {
        return displayedTransactions;
    }

    /** Null once the transaction is deleted or hidden. */
    public LiveData<TransactionWithDetails> getTransaction(String id) {
        return Transformations.map(allTransactions, list -> {
            for (TransactionWithDetails item : list) {
                if (item.transaction.id.equals(id)) {
                    return item;
                }
            }
            return null;
        });
    }

    public LiveData<TransactionFilterState> getFilterState() {
        return filterState;
    }

    @NonNull
    public TransactionFilterState getCurrentFilterState() {
        TransactionFilterState state = filterState.getValue();
        return state != null ? state : new TransactionFilterState();
    }

    public void setSearchQuery(@NonNull String query) {
        if (!query.equals(getCurrentFilterState().searchQuery)) {
            filterState.setValue(getCurrentFilterState().withSearchQuery(query));
        }
    }

    public void toggleSortOrder() {
        TransactionFilterState state = getCurrentFilterState();
        filterState.setValue(state.withSortOrder(state.sortOrder == TransactionFilterState.SortOrder.NEWEST_FIRST
                ? TransactionFilterState.SortOrder.OLDEST_FIRST : TransactionFilterState.SortOrder.NEWEST_FIRST));
    }

    public void applyDialogFilters(@NonNull TransactionFilterState.DateFilterOption dateOption,
                                   @Nullable Long fromMillis, @Nullable Long toMillis,
                                   @Nullable String type, @Nullable String categoryId, @Nullable String tagId) {
        filterState.setValue(getCurrentFilterState()
                .withDialogFilters(dateOption, fromMillis, toMillis, type, categoryId).withTagId(tagId));
    }

    /** Removes the date filter only, from its chip's close icon. */
    public void clearDateFilter() {
        TransactionFilterState s = getCurrentFilterState();
        applyDialogFilters(TransactionFilterState.DateFilterOption.ALL, null, null,
                s.typeFilter, s.categoryIdFilter, s.tagIdFilter);
    }

    public void clearTypeFilter() {
        TransactionFilterState s = getCurrentFilterState();
        applyDialogFilters(s.dateFilterOption, s.customFromMillis, s.customToMillis,
                null, s.categoryIdFilter, s.tagIdFilter);
    }

    public void clearCategoryFilter() {
        TransactionFilterState s = getCurrentFilterState();
        applyDialogFilters(s.dateFilterOption, s.customFromMillis, s.customToMillis,
                s.typeFilter, null, s.tagIdFilter);
    }

    public void clearFilters() {
        filterState.setValue(getCurrentFilterState().resetFilters());
    }

    /** A null tag shows every transaction. */
    public void filterByTag(@Nullable String tagId) {
        filterState.setValue(getCurrentFilterState().withTagId(tagId));
    }

    @Nullable
    public String getTagFilter() {
        return getCurrentFilterState().tagIdFilter;
    }

    public void saveTransaction(TransactionEntity transaction, List<String> tagIds,
                                RepositoryCallback<TransactionEntity> callback) {
        repository.add(transaction, tagIds, callback);
    }

    public void updateTransaction(TransactionEntity transaction, List<String> tagIds,
                                  RepositoryCallback<TransactionEntity> callback) {
        repository.update(transaction, tagIds, callback);
    }

    public LiveData<Boolean> getShowHidden() {
        return showHidden;
    }

    public boolean isShowingHidden() {
        return Boolean.TRUE.equals(showHidden.getValue());
    }

    public void setShowHidden(boolean show) {
        if (show != isShowingHidden()) {
            showHidden.setValue(show);
        }
    }

    public void setHidden(String id, boolean hidden, RepositoryCallback<Void> callback) {
        repository.setHidden(id, hidden, callback);
    }

    /** A soft delete, so the deletion syncs to the cloud. */
    public void deleteTransaction(String id, RepositoryCallback<Void> callback) {
        repository.delete(id, callback);
    }
}

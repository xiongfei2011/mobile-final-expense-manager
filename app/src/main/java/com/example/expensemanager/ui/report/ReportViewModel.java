package com.example.expensemanager.ui.report;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.expensemanager.data.repository.ReportRepository;
import com.example.expensemanager.util.DateRanges;

import java.time.YearMonth;

/** Keeps the chosen month of the Report tab across rotation. */
public class ReportViewModel extends AndroidViewModel {
    private final MutableLiveData<YearMonth> month = new MutableLiveData<>(YearMonth.now(DateRanges.ZONE));
    private final LiveData<MonthReport> report;
    /** Whether the spending chart groups the month by week instead of by day. */
    private boolean weekly;

    public ReportViewModel(@NonNull Application application) {
        super(application);
        ReportRepository repository = ReportRepository.getInstance(application);
        report = Transformations.switchMap(month, chosen ->
                Transformations.map(repository.observeRows(chosen), rows -> new MonthReport(chosen, rows)));
    }

    public LiveData<YearMonth> getMonth() {
        return month;
    }

    public LiveData<MonthReport> getReport() {
        return report;
    }

    public boolean isWeekly() {
        return weekly;
    }

    public void setWeekly(boolean weekly) {
        this.weekly = weekly;
    }

    public void moveMonth(int months) {
        month.setValue(month.getValue().plusMonths(months));
    }
}

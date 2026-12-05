package com.example.expensemanager.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.data.model.LocalUser;
import com.example.expensemanager.data.model.ReportRow;
import com.example.expensemanager.util.DateRanges;

import java.time.YearMonth;
import java.util.List;

public class ReportRepository {
    public static final int COMPARED_MONTHS = 6;

    private static volatile ReportRepository instance;

    private final AppDatabase db;

    public ReportRepository(AppDatabase db) {
        this.db = db;
    }

    public static ReportRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (ReportRepository.class) {
                if (instance == null) {
                    instance = new ReportRepository(AppDatabase.getInstance(context));
                }
            }
        }
        return instance;
    }

    public LiveData<List<ReportRow>> observeRows(YearMonth month) {
        long from = DateRanges.month(month.minusMonths(COMPARED_MONTHS - 1)).from;
        long to = DateRanges.month(month).to;
        return db.reportDao().observeRows(LocalUser.ID, from, to);
    }

    public List<ReportRow> getRows(long from, long to) {
        return db.reportDao().getRows(LocalUser.ID, from, to);
    }

    public List<ReportRow> getAllRows() {
        return db.reportDao().getRows(LocalUser.ID, Long.MIN_VALUE, Long.MAX_VALUE);
    }
}

package com.example.expensemanager.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.data.model.LocalUser;
import com.example.expensemanager.data.model.ReportRow;
import com.example.expensemanager.util.DateRanges;

import java.time.YearMonth;
import java.util.List;

/** Read-only data for the Report tab. */
public class ReportRepository {
    /** The month comparison chart shows this many months, ending with the chosen one. */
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

    /** Every transaction from the start of the compared months to the end of {@code month}. */
    public LiveData<List<ReportRow>> observeRows(YearMonth month) {
        long from = DateRanges.month(month.minusMonths(COMPARED_MONTHS - 1)).from;
        long to = DateRanges.month(month).to;
        return db.reportDao().observeRows(LocalUser.ID, from, to);
    }

    /** Transactions dated in [from, to), oldest first. Blocks: call it off the main thread. */
    public List<ReportRow> getRows(long from, long to) {
        return db.reportDao().getRows(LocalUser.ID, from, to);
    }

    /** Every transaction, oldest first. Blocks: call it off the main thread. */
    public List<ReportRow> getAllRows() {
        return db.reportDao().getRows(LocalUser.ID, Long.MIN_VALUE, Long.MAX_VALUE);
    }
}

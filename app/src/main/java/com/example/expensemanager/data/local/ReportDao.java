package com.example.expensemanager.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Query;

import com.example.expensemanager.data.model.ReportRow;

import java.util.List;

@Dao
public interface ReportDao {
    /** Hidden transactions are included so totals match the overview; the export leaves them out. */
    String ROWS = "SELECT t.date, t.type, t.categoryId, c.name AS categoryName, c.color AS categoryColor, t.amountVnd, t.note, t.isHidden"
            + " FROM transactions t JOIN categories c ON c.id = t.categoryId"
            + " WHERE t.userId = :userId AND t.isDeleted = 0 AND t.date >= :from AND t.date < :to"
            + " ORDER BY t.date, t.createdAt";

    @Query(ROWS)
    LiveData<List<ReportRow>> observeRows(String userId, long from, long to);

    @Query(ROWS)
    List<ReportRow> getRows(String userId, long from, long to);
}

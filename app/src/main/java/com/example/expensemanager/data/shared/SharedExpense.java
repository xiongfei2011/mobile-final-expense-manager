package com.example.expensemanager.data.shared;

import androidx.annotation.Nullable;

import com.google.firebase.firestore.DocumentSnapshot;

/** One spending a member recorded against a shared budget. */
public final class SharedExpense {
    public final String id;
    public final long amountVnd;
    @Nullable
    public final String note;
    public final String byUid;
    public final String byName;
    public final long date;
    final String month;

    private SharedExpense(DocumentSnapshot doc) {
        id = doc.getId();
        Long amount = doc.getLong("amountVnd");
        amountVnd = amount == null ? 0 : amount;
        note = doc.getString("note");
        byUid = String.valueOf(doc.getString("byUid"));
        byName = String.valueOf(doc.getString("byName"));
        Long at = doc.getLong("date");
        date = at == null ? 0 : at;
        month = String.valueOf(doc.getString("month"));
    }

    static SharedExpense from(DocumentSnapshot doc) {
        return new SharedExpense(doc);
    }
}

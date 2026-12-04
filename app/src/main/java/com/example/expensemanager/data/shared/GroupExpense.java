package com.example.expensemanager.data.shared;

import androidx.annotation.Nullable;

import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A group spending: {@code paidByUid} paid it for {@code splitUids}, shared equally. A settlement is
 * the same with one person in the split: "A paid B back".
 */
public final class GroupExpense {
    public final String id;
    public final long amountVnd;
    @Nullable
    public final String note;
    public final String paidByUid;
    public final String paidByName;
    public final List<String> splitUids;
    public final boolean settlement;
    public final String byUid;
    public final long date;

    private GroupExpense(DocumentSnapshot doc) {
        id = doc.getId();
        Long amount = doc.getLong("amountVnd");
        amountVnd = amount == null ? 0 : amount;
        note = doc.getString("note");
        paidByUid = String.valueOf(doc.getString("paidByUid"));
        paidByName = String.valueOf(doc.getString("paidByName"));
        List<String> split = new ArrayList<>();
        if (doc.get("splitUids") instanceof List) {
            for (Object uid : (List<?>) doc.get("splitUids")) {
                split.add(String.valueOf(uid));
            }
        }
        splitUids = Collections.unmodifiableList(split);
        settlement = Boolean.TRUE.equals(doc.getBoolean("settlement"));
        byUid = String.valueOf(doc.getString("byUid"));
        Long at = doc.getLong("date");
        date = at == null ? 0 : at;
    }

    static GroupExpense from(DocumentSnapshot doc) {
        return new GroupExpense(doc);
    }
}

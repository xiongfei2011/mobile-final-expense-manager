package com.example.expensemanager.data.shared;

import androidx.annotation.Nullable;

import com.example.expensemanager.data.model.BudgetEntity;
import com.example.expensemanager.data.model.BudgetProgress;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** A monthly budget several signed-in people spend against; lives only in Firestore. */
public final class SharedBudget {
    public final String id;
    public final String name;
    public final long limitAmount;
    public final String ownerUid;
    /** uid to the name shown to the other members. */
    public final Map<String, String> memberNames;
    /** Spent in {@link #month}. */
    public final long spent;
    public final String month;

    SharedBudget(String id, String name, long limitAmount, String ownerUid,
                 Map<String, String> memberNames, long spent, String month) {
        this.id = id;
        this.name = name;
        this.limitAmount = limitAmount;
        this.ownerUid = ownerUid;
        this.memberNames = memberNames;
        this.spent = spent;
        this.month = month;
    }

    static SharedBudget from(DocumentSnapshot doc, String month) {
        Map<String, String> names = new LinkedHashMap<>();
        if (doc.get("memberNames") instanceof Map) {
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) doc.get("memberNames")).entrySet()) {
                names.put(String.valueOf(entry.getKey()), String.valueOf(entry.getValue()));
            }
        }
        return new SharedBudget(doc.getId(), String.valueOf(doc.getString("name")),
                longOf(doc.get("limitAmount")), String.valueOf(doc.getString("ownerUid")),
                Collections.unmodifiableMap(names), spentIn(doc.get("spent"), month), month);
    }

    /** {@code spent} holds one running total per month, keyed "yyyy-MM". */
    static long spentIn(@Nullable Object spentByMonth, String month) {
        return spentByMonth instanceof Map ? longOf(((Map<?, ?>) spentByMonth).get(month)) : 0;
    }

    private static long longOf(@Nullable Object value) {
        return value instanceof Number ? ((Number) value).longValue() : 0;
    }

    public boolean isOwner(String uid) {
        return ownerUid.equals(uid);
    }

    /** The same shape as a personal budget, so the budget cards, colours and advice are reused. */
    public BudgetProgress toProgress() {
        BudgetEntity budget = new BudgetEntity();
        budget.id = id;
        budget.month = month;
        budget.limitAmount = Math.max(1, limitAmount); // percent() divides by it
        BudgetProgress progress = new BudgetProgress();
        progress.budget = budget;
        progress.categoryName = name;
        progress.spent = spent;
        return progress;
    }
}

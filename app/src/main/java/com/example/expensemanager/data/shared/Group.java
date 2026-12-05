package com.example.expensemanager.data.shared;

import com.google.firebase.firestore.DocumentSnapshot;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** A group that splits spending, e.g. a trip; lives only in Firestore. */
public final class Group {
    public final String id;
    public final String name;
    public final String ownerUid;
    /** uid to the name shown to the other members. */
    public final Map<String, String> memberNames;
    /** uid to balance, see {@link GroupMath}: above 0 the others owe them. Missing means 0. */
    public final Map<String, Long> balances;

    Group(String id, String name, String ownerUid, Map<String, String> memberNames, Map<String, Long> balances) {
        this.id = id;
        this.name = name;
        this.ownerUid = ownerUid;
        this.memberNames = memberNames;
        this.balances = balances;
    }

    static Group from(DocumentSnapshot doc) {
        Map<String, String> names = new LinkedHashMap<>();
        if (doc.get("memberNames") instanceof Map) {
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) doc.get("memberNames")).entrySet()) {
                names.put(String.valueOf(entry.getKey()), String.valueOf(entry.getValue()));
            }
        }
        Map<String, Long> balances = new LinkedHashMap<>();
        if (doc.get("balances") instanceof Map) {
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) doc.get("balances")).entrySet()) {
                if (entry.getValue() instanceof Number) {
                    balances.put(String.valueOf(entry.getKey()), ((Number) entry.getValue()).longValue());
                }
            }
        }
        return new Group(doc.getId(), String.valueOf(doc.getString("name")), String.valueOf(doc.getString("ownerUid")),
                Collections.unmodifiableMap(names), Collections.unmodifiableMap(balances));
    }

    public long balanceOf(String uid) {
        Long balance = balances.get(uid);
        return balance == null ? 0 : balance;
    }

    public boolean isOwner(String uid) {
        return ownerUid.equals(uid);
    }

    /** A member's name; someone who left keeps the name saved on their spending, else the uid. */
    public String nameOf(String uid) {
        String name = memberNames.get(uid);
        return name == null ? uid : name;
    }
}

package com.example.expensemanager.data.shared;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Splitting group spending. A balance above 0 means the others owe that member; below 0, the member
 * owes. Every member's balances add up to 0.
 */
public final class GroupMath {
    private GroupMath() {
    }

    /** One payment that settles debts: {@code from} pays {@code to}. */
    public static final class Transfer {
        public final String from;
        public final String to;
        public final long amount;

        Transfer(String from, String to, long amount) {
            this.from = from;
            this.to = to;
            this.amount = amount;
        }
    }

    /**
     * Each person's equal share of {@code amount}, in the order given. Whole đồng: the first
     * people take the remainder, one đồng each, so the shares always add up to the amount.
     */
    public static Map<String, Long> shares(long amount, List<String> splitUids) {
        Map<String, Long> shares = new LinkedHashMap<>();
        long base = amount / splitUids.size();
        long remainder = amount % splitUids.size();
        for (int i = 0; i < splitUids.size(); i++) {
            shares.merge(splitUids.get(i), base + (i < remainder ? 1 : 0), Long::sum);
        }
        return shares;
    }

    /** How a spending changes the balances: the payer is owed it all, each person owes their share. */
    public static Map<String, Long> expenseChanges(long amount, String paidBy, List<String> splitUids) {
        Map<String, Long> changes = new LinkedHashMap<>();
        changes.put(paidBy, amount);
        for (Map.Entry<String, Long> share : shares(amount, splitUids).entrySet()) {
            changes.merge(share.getKey(), -share.getValue(), Long::sum);
        }
        return changes;
    }

    /**
     * Who pays whom so that everyone ends at 0: the biggest debtor pays the biggest creditor, again
     * and again. At most one payment fewer than the people involved.
     */
    public static List<Transfer> settle(Map<String, Long> balances) {
        List<Map.Entry<String, Long>> owed = new ArrayList<>();
        List<Map.Entry<String, Long>> owing = new ArrayList<>();
        for (Map.Entry<String, Long> balance : balances.entrySet()) {
            if (balance.getValue() > 0) {
                owed.add(new AbstractMap.SimpleEntry<>(balance));
            } else if (balance.getValue() < 0) {
                owing.add(new AbstractMap.SimpleEntry<>(balance.getKey(), -balance.getValue()));
            }
        }
        owed.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        owing.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        List<Transfer> transfers = new ArrayList<>();
        int i = 0;
        int j = 0;
        while (i < owing.size() && j < owed.size()) {
            Map.Entry<String, Long> debtor = owing.get(i);
            Map.Entry<String, Long> creditor = owed.get(j);
            long amount = Math.min(debtor.getValue(), creditor.getValue());
            transfers.add(new Transfer(debtor.getKey(), creditor.getKey(), amount));
            debtor.setValue(debtor.getValue() - amount);
            creditor.setValue(creditor.getValue() - amount);
            if (debtor.getValue() == 0) {
                i++;
            }
            if (creditor.getValue() == 0) {
                j++;
            }
        }
        return transfers;
    }
}

package com.example.expensemanager.data.shared;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class GroupMath {
    private GroupMath() {
    }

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

    public static Map<String, Long> shares(long amount, List<String> splitUids) {
        Map<String, Long> shares = new LinkedHashMap<>();
        long base = amount / splitUids.size();
        long remainder = amount % splitUids.size();
        for (int i = 0; i < splitUids.size(); i++) {
            shares.merge(splitUids.get(i), base + (i < remainder ? 1 : 0), Long::sum);
        }
        return shares;
    }

    public static Map<String, Long> expenseChanges(long amount, String paidBy, List<String> splitUids) {
        Map<String, Long> changes = new LinkedHashMap<>();
        changes.put(paidBy, amount);
        for (Map.Entry<String, Long> share : shares(amount, splitUids).entrySet()) {
            changes.merge(share.getKey(), -share.getValue(), Long::sum);
        }
        return changes;
    }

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

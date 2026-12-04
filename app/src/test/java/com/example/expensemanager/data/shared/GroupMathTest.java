package com.example.expensemanager.data.shared;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GroupMathTest {
    @Test
    public void sharesAddUpToTheAmountInWholeDong() {
        Map<String, Long> shares = GroupMath.shares(100_000, Arrays.asList("a", "b", "c"));
        assertEquals(33_334L, (long) shares.get("a"));
        assertEquals(33_333L, (long) shares.get("b"));
        assertEquals(33_333L, (long) shares.get("c"));
    }

    @Test
    public void thePayerIsOwedWhatTheOthersShare() {
        Map<String, Long> changes = GroupMath.expenseChanges(300_000, "a", Arrays.asList("a", "b", "c"));
        assertEquals(200_000L, (long) changes.get("a"));
        assertEquals(-100_000L, (long) changes.get("b"));
        assertEquals(-100_000L, (long) changes.get("c"));
        assertEquals("A payer outside the split is owed everything",
                300_000L, (long) GroupMath.expenseChanges(300_000, "d", Arrays.asList("a", "b")).get("d"));
    }

    @Test
    public void settlingUsesFewPaymentsAndClearsEveryone() {
        Map<String, Long> balances = new HashMap<>();
        balances.put("an", 250_000L);
        balances.put("binh", 50_000L);
        balances.put("chi", -100_000L);
        balances.put("dung", -200_000L);
        balances.put("em", 0L);
        List<GroupMath.Transfer> transfers = GroupMath.settle(balances);
        assertTrue(transfers.size() <= 3);
        Map<String, Long> after = new HashMap<>(balances);
        for (GroupMath.Transfer transfer : transfers) {
            assertTrue(transfer.amount > 0);
            after.merge(transfer.from, transfer.amount, Long::sum);
            after.merge(transfer.to, -transfer.amount, Long::sum);
        }
        for (long left : after.values()) {
            assertEquals(0, left);
        }
        assertEquals("dung", transfers.get(0).from);
        assertEquals("an", transfers.get(0).to);
        assertEquals(200_000, transfers.get(0).amount);
    }

    @Test
    public void nothingToSettleWhenEveryoneIsEven() {
        Map<String, Long> balances = new HashMap<>();
        balances.put("a", 0L);
        assertTrue(GroupMath.settle(balances).isEmpty());
    }
}

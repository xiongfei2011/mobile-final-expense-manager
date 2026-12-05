package com.example.expensemanager.data.shared;

import static org.junit.Assert.assertEquals;

import com.example.expensemanager.data.model.BudgetProgress;

import org.junit.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class SharedBudgetTest {
    @Test
    public void spentIsReadForTheAskedMonthOnly() {
        Map<String, Object> spent = new HashMap<>();
        spent.put("2026-11", 300_000L);
        spent.put("2026-12", 120_000L);
        assertEquals(120_000, SharedBudget.spentIn(spent, "2026-12"));
        assertEquals(0, SharedBudget.spentIn(spent, "2027-01"));
        assertEquals(0, SharedBudget.spentIn(null, "2026-12"));
    }

    @Test
    public void aSharedBudgetBecomesABudgetCard() {
        SharedBudget budget = new SharedBudget("code123", "Gia đình", 1_000_000, "owner",
                Collections.singletonMap("owner", "An"), 850_000, "2026-12");
        BudgetProgress card = budget.toProgress();
        assertEquals("code123", card.budget.id);
        assertEquals("Gia đình", card.categoryName);
        assertEquals(85, card.percent());
        assertEquals(150_000, card.remaining());
    }
}

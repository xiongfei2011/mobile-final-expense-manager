package com.example.expensemanager.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Examples from docs/data-model.md, section 5.2. */
public class MoneyUtilsTest {
    @Test
    public void vndIsUnchanged() {
        assertEquals(120_000L, MoneyUtils.toVnd(120_000L, "VND", "1"));
    }

    @Test
    public void usdIsStoredInCentsAndConverted() {
        assertEquals(508_000L, MoneyUtils.toVnd(2_000L, "USD", "25400"));
    }

    @Test
    public void conversionRoundsHalfUp() {
        // 9.99 × 25,400.5 = 253,750.995 → 253,751
        assertEquals(253_751L, MoneyUtils.toVnd(999L, "USD", "25400.5"));
    }

    @Test
    public void typedAmountIsWholeDongOrZero() {
        assertEquals(850_000L, MoneyUtils.parseVnd(" 850000 "));
        assertEquals(0L, MoneyUtils.parseVnd(""));
        assertEquals(0L, MoneyUtils.parseVnd("."));
        assertEquals(0L, MoneyUtils.parseVnd("99999999999999999999"));
    }

    @Test
    public void currencyWithoutDecimalsIsConvertedDirectly() {
        assertEquals(247_800L, MoneyUtils.toVnd(1_500L, "JPY", "165.2"));
    }
}

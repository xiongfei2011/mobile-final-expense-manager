package com.example.expensemanager.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.example.expensemanager.data.model.ExchangeRateEntity;

import org.junit.Test;

import java.math.BigDecimal;

/** Examples from docs/data-model.md, section 5.2 and 5.3. */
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
    public void parseAmountHandlesDecimalsAndRejectsExcessPrecision() {
        assertEquals(2_000L, MoneyUtils.parseAmount("20", "USD"));
        assertEquals(2_050L, MoneyUtils.parseAmount("20.5", "USD"));
        assertEquals(2_050L, MoneyUtils.parseAmount("20,50", "USD"));
        assertEquals(0L, MoneyUtils.parseAmount("20.125", "USD"));
        assertEquals(0L, MoneyUtils.parseAmount("1,200.50", "USD"));
        assertEquals(0L, MoneyUtils.parseAmount("0", "USD"));
        assertEquals(0L, MoneyUtils.parseAmount("-5", "USD"));
        assertEquals(0L, MoneyUtils.parseAmount("12.5", "JPY"));
        assertEquals(1_500L, MoneyUtils.parseAmount("1500", "JPY"));
    }

    @Test
    public void currencyWithoutDecimalsIsConvertedDirectly() {
        assertEquals(247_800L, MoneyUtils.toVnd(1_500L, "JPY", "165.2"));
    }

    @Test
    public void displayConversionMatchesDocExample() {
        // 13,197,342 / 25,400 = 519.58039... -> 519.58 USD
        assertEquals(new BigDecimal("519.58"),
                MoneyUtils.vndToDisplay(13_197_342L, "USD", "25400"));
        assertEquals(new BigDecimal("120000"),
                MoneyUtils.vndToDisplay(120_000L, "VND", null));
    }

    @Test
    public void missingOrNonPositiveRateNeverDefaultsToOne() {
        assertThrows(IllegalArgumentException.class, () -> MoneyUtils.toVnd(2_000L, "USD", null));
        assertThrows(IllegalArgumentException.class, () -> MoneyUtils.toVnd(2_000L, "USD", "0"));
        assertThrows(IllegalArgumentException.class, () -> MoneyUtils.vndToDisplay(508_000L, "USD", null));
        assertThrows(IllegalArgumentException.class, () -> MoneyUtils.vndToDisplay(508_000L, "USD", "-10"));

        // Formatter falls back to VND when rate is missing instead of showing 508,000 USD.
        String fallback = CurrencyFormatter.formatDisplay(508_000L, "USD", null);
        assertTrue(fallback.contains("508.000"));
        assertTrue(!fallback.contains("USD"));

        ExchangeRateEntity usdRate = new ExchangeRateEntity();
        usdRate.currency = "USD";
        usdRate.rateToVnd = "25400";
        assertEquals("519,58 USD", CurrencyFormatter.formatDisplay(13_197_342L, "USD", usdRate));
        assertEquals("20,00 USD", CurrencyFormatter.formatOriginal(2_000L, "USD"));
    }
}

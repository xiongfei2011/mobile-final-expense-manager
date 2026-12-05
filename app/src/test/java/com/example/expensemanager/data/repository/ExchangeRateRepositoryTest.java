package com.example.expensemanager.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.example.expensemanager.data.model.ExchangeRateEntity;

import org.junit.Test;

import java.util.List;
import java.util.Map;

public class ExchangeRateRepositoryTest {
    @Test
    public void parsesUsdBaseRatesIntoVndRates() {
        String json = "{\"result\":\"success\",\"base_code\":\"USD\",\"rates\":{"
                + "\"USD\":1,\"VND\":25400,\"EUR\":0.92,\"JPY\":150,\"GBP\":0.79}}";
        long now = 1_700_000_000_000L;

        List<ExchangeRateEntity> list = ExchangeRateRepository.parseRatesJson(json, now);
        Map<String, ExchangeRateEntity> map = ExchangeRateRepository.toMap(list);

        assertEquals("1", map.get("VND").rateToVnd);
        assertEquals("25400", map.get("USD").rateToVnd);
        // 25400 / 0.92 = 27608.6957
        assertEquals("27608.6957", map.get("EUR").rateToVnd);
        // 25400 / 150 = 169.3333
        assertEquals("169.3333", map.get("JPY").rateToVnd);
        assertEquals(now, map.get("USD").updatedAt);
    }

    @Test
    public void rejectsFailedOrIncompletePayload() {
        assertThrows(IllegalArgumentException.class,
                () -> ExchangeRateRepository.parseRatesJson("{\"result\":\"error\"}", 1));
        assertThrows(IllegalArgumentException.class,
                () -> ExchangeRateRepository.parseRatesJson("{\"result\":\"success\",\"rates\":{\"USD\":1}}", 1));
    }

    @Test
    public void staleCheckRespects24HourThreshold() {
        long now = 10_000_000_000L;
        ExchangeRateEntity fresh = new ExchangeRateEntity();
        fresh.updatedAt = now - ExchangeRateRepository.STALE_AFTER_MS;
        assertFalse(ExchangeRateRepository.isStale(fresh, now));

        ExchangeRateEntity old = new ExchangeRateEntity();
        old.updatedAt = now - ExchangeRateRepository.STALE_AFTER_MS - 1;
        assertTrue(ExchangeRateRepository.isStale(old, now));
        assertTrue(ExchangeRateRepository.isStale(null, now));
    }
}

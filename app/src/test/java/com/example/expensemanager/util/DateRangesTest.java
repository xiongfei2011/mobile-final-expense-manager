package com.example.expensemanager.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;

public class DateRangesTest {
    @Test
    public void novemberStartsAndEndsAtMidnightVietnamTime() {
        DateRanges.Range november = DateRanges.month(YearMonth.of(2026, 11));
        assertEquals(Instant.parse("2026-10-31T17:00:00Z").toEpochMilli(), november.from);
        assertEquals(Instant.parse("2026-11-30T17:00:00Z").toEpochMilli(), november.to);
    }

    @Test
    public void earlyMorningOfFirstBelongsToNewMonth() {
        // 01:30 on 1 Nov in Vietnam is still 31 Oct in UTC (docs/data-model.md, section 6.2).
        long time = Instant.parse("2026-10-31T18:30:00Z").toEpochMilli();
        assertEquals(YearMonth.of(2026, 11), DateRanges.monthOf(time));
        assertTrue(DateRanges.month(YearMonth.of(2026, 11)).contains(time));
        assertFalse(DateRanges.month(YearMonth.of(2026, 10)).contains(time));
    }

    @Test
    public void rangeEndIsExcluded() {
        DateRanges.Range november = DateRanges.month(YearMonth.of(2026, 11));
        assertTrue(november.contains(november.to - 1));
        assertFalse(november.contains(november.to));
        assertTrue(DateRanges.month(YearMonth.of(2026, 12)).contains(november.to));
    }

    @Test
    public void weekStartsOnMonday() {
        // 26 Nov 2026 is a Thursday; its week starts on Monday 23 Nov.
        DateRanges.Range week = DateRanges.week(LocalDate.of(2026, 11, 26));
        assertEquals(DateRanges.day(LocalDate.of(2026, 11, 23)).from, week.from);
        assertEquals(DateRanges.day(LocalDate.of(2026, 11, 30)).from, week.to);
    }
}

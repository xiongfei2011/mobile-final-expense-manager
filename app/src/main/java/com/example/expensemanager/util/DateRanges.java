package com.example.expensemanager.util;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;

/**
 * Time ranges from docs/data-model.md, section 6. Every range is half-open:
 * {@code from} is included, {@code to} is not.
 */
public final class DateRanges {
    public static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    /** How a day is shown and typed everywhere in the app; formats an Instant in {@link #ZONE}. */
    public static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZONE);
    private static final DateTimeFormatter DAY_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZONE);

    private DateRanges() {
    }

    /** "05/12/2026 09:30" for a stored timestamp. */
    public static String formatDateTime(long epochMillis) {
        return DAY_TIME.format(Instant.ofEpochMilli(epochMillis));
    }

    public static Range day(LocalDate day) {
        return between(day, day.plusDays(1));
    }

    /** The week containing {@code day}, starting on Monday. */
    public static Range week(LocalDate day) {
        LocalDate monday = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return between(monday, monday.plusWeeks(1));
    }

    public static Range month(YearMonth month) {
        return between(month.atDay(1), month.plusMonths(1).atDay(1));
    }

    /** The month that an epoch-millisecond timestamp falls in, in Vietnam time. */
    public static YearMonth monthOf(long epochMillis) {
        return YearMonth.from(Instant.ofEpochMilli(epochMillis).atZone(ZONE));
    }

    private static Range between(LocalDate fromDay, LocalDate toDay) {
        return new Range(startOf(fromDay), startOf(toDay));
    }

    private static long startOf(LocalDate day) {
        return day.atStartOfDay(ZONE).toInstant().toEpochMilli();
    }

    /** {@code from <= date < to}, both in epoch milliseconds. */
    public static final class Range {
        public final long from;
        public final long to;

        public Range(long from, long to) {
            this.from = from;
            this.to = to;
        }

        public boolean contains(long epochMillis) {
            return epochMillis >= from && epochMillis < to;
        }
    }
}

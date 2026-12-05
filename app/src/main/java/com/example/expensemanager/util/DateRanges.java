package com.example.expensemanager.util;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;

public final class DateRanges {
    public static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    public static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZONE);
    private static final DateTimeFormatter DAY_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZONE);

    private DateRanges() {
    }

    public static String formatDateTime(long epochMillis) {
        return DAY_TIME.format(Instant.ofEpochMilli(epochMillis));
    }

    public static Range day(LocalDate day) {
        return between(day, day.plusDays(1));
    }

    public static Range week(LocalDate day) {
        LocalDate monday = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return between(monday, monday.plusWeeks(1));
    }

    public static Range month(YearMonth month) {
        return between(month.atDay(1), month.plusMonths(1).atDay(1));
    }

    public static YearMonth monthOf(long epochMillis) {
        return YearMonth.from(Instant.ofEpochMilli(epochMillis).atZone(ZONE));
    }

    private static Range between(LocalDate fromDay, LocalDate toDay) {
        return new Range(startOf(fromDay), startOf(toDay));
    }

    private static long startOf(LocalDate day) {
        return day.atStartOfDay(ZONE).toInstant().toEpochMilli();
    }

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

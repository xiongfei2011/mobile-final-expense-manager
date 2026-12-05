package com.example.expensemanager.ui.transaction;

import androidx.annotation.NonNull;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class VoiceParser {
    private static final Pattern AMOUNT = Pattern.compile(
            "(\\d+(?:[.,]\\d+)*)(?!\\d)"
                    + "(?:\\s*(k|nghìn|ngàn|nghin|ngan|triệu|trieu|tr|củ|trăm|tỷ|tỉ|thousands?|millions?|billions?|hundreds?)(?![\\p{L}\\d]))?"
                    + "(\\s*(?:rưỡi|rưởi)(?![\\p{L}]))?"
                    + "(\\s*(?:(?:đồng|dong|đ|vnđ|vnd)(?![\\p{L}])|₫))?",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern THOUSANDS = Pattern.compile("\\d{1,3}([.,]\\d{3})+");

    public static final class Result {
        public final long amountVnd;
        @NonNull
        public final String note;

        Result(long amountVnd, @NonNull String note) {
            this.amountVnd = amountVnd;
            this.note = note;
        }
    }

    private VoiceParser() {
    }

    @NonNull
    public static Result parse(@NonNull String spoken) {
        List<int[]> unitSpans = new ArrayList<>();
        BigDecimal unitTotal = BigDecimal.ZERO;
        int[] biggestBare = null;
        BigDecimal biggestBareValue = BigDecimal.ZERO;

        Matcher m = AMOUNT.matcher(spoken);
        while (m.find()) {
            BigDecimal number = number(m.group(1));
            if (m.group(2) == null && m.group(3) == null) {
                if (number.compareTo(biggestBareValue) > 0) {
                    biggestBareValue = number;
                    biggestBare = new int[]{m.start(), m.end()};
                }
                continue;
            }
            BigDecimal scale = scale(m.group(2));
            if (m.group(3) != null) {
                number = number.add(new BigDecimal("0.5"));
            }
            unitTotal = unitTotal.add(number.multiply(scale));
            unitSpans.add(new int[]{m.start(), m.end()});
        }

        BigDecimal amount = unitTotal;
        if (unitSpans.isEmpty() && biggestBare != null) {
            amount = biggestBareValue;
            unitSpans.add(biggestBare);
        }
        long vnd;
        try {
            vnd = amount.setScale(0, RoundingMode.HALF_UP).longValueExact();
        } catch (ArithmeticException tooBig) {
            vnd = 0;
        }
        if (vnd <= 0) {
            return new Result(0, spoken.trim());
        }

        StringBuilder note = new StringBuilder(spoken);
        for (int i = unitSpans.size() - 1; i >= 0; i--) {
            note.replace(unitSpans.get(i)[0], unitSpans.get(i)[1], " ");
        }
        return new Result(vnd, note.toString().replaceAll("\\s+", " ").trim());
    }

    private static BigDecimal number(String digits) {
        if (THOUSANDS.matcher(digits).matches()) {
            return new BigDecimal(digits.replaceAll("[.,]", ""));
        }
        String decimal = digits.replace(',', '.');
        int first = decimal.indexOf('.');
        if (first >= 0 && decimal.indexOf('.', first + 1) >= 0) {
            decimal = decimal.replace(".", "");
        }
        return new BigDecimal(decimal);
    }

    private static BigDecimal scale(String unit) {
        if (unit == null) {
            return BigDecimal.ONE;
        }
        String word = unit.toLowerCase(java.util.Locale.ROOT);
        if (word.endsWith("s") && word.length() > 2) {
            word = word.substring(0, word.length() - 1);
        }
        switch (word) {
            case "trăm":
            case "hundred":
                return BigDecimal.valueOf(100);
            case "k":
            case "nghìn":
            case "ngàn":
            case "nghin":
            case "ngan":
            case "thousand":
                return BigDecimal.valueOf(1_000);
            case "tỷ":
            case "tỉ":
            case "billion":
                return BigDecimal.valueOf(1_000_000_000);
            default:
                return BigDecimal.valueOf(1_000_000);
        }
    }
}

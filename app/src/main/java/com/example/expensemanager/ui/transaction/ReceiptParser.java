package com.example.expensemanager.ui.transaction;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds the total and the shop name in the text lines read from a receipt photo. Plain Java, so it
 * is unit tested; the lines come from ML Kit with their position, because a receipt often prints
 * the label ("Tổng cộng") and its amount as two separate columns of the same row.
 */
public final class ReceiptParser {
    /** One recognized line and where it sits on the photo, in pixels from the top. */
    public static final class Line {
        final String text;
        final int top;
        final int bottom;

        public Line(String text, int top, int bottom) {
            this.text = text;
            this.top = top;
            this.bottom = bottom;
        }

        int center() {
            return (top + bottom) / 2;
        }
    }

    /** Labels of the amount to pay, most certain first ("tong tien hang" is often before a discount). */
    private static final String[] TOTAL_WORDS = {"tong thanh toan", "can thanh toan", "phai thanh toan",
            "phai tra", "thanh toan", "tong cong", "grand total", "amount due", "total", "tong tien", "tong"};
    /** Rows that hold money but not the total: cash handed over, change, discounts. */
    private static final String[] NOT_TOTAL_WORDS = {"tien thua", "tra lai", "khach dua", "tien khach",
            "tien mat", "giam gia", "chiet khau", "change", "cash", "discount"};
    private static final Pattern DATE_OR_TIME = Pattern.compile(
            "\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4}|\\d{1,2}:\\d{2}(:\\d{2})?");
    private static final Pattern NUMBER = Pattern.compile("\\d[\\d.,]*\\d|\\d");
    private static final Pattern GROUPED = Pattern.compile("\\d{1,3}([.,]\\d{3})+");
    private static final Pattern CENTS = Pattern.compile("(.*)[.,]\\d{2}");
    private static final long SMALLEST = 1_000;
    private static final long LARGEST = 1_000_000_000;
    private static final int NOTE_LENGTH = 40;

    private ReceiptParser() {
    }

    /** The total in đồng (0 when none was found) and the shop name as the note ("" when none). */
    public static VoiceParser.Result parse(List<Line> lines) {
        List<Line> sorted = new ArrayList<>(lines);
        sorted.sort(Comparator.comparingInt(line -> line.top));
        return new VoiceParser.Result(total(sorted), shopName(sorted));
    }

    private static long total(List<Line> lines) {
        for (String word : TOTAL_WORDS) {
            // The last matching row is the final one, after subtotals.
            for (int i = lines.size() - 1; i >= 0; i--) {
                Line label = lines.get(i);
                String text = CategorySuggester.normalize(label.text);
                if (!containsWord(text, word) || isNotTotal(text)) {
                    continue;
                }
                long sameRow = largestNear(lines, label, label.top, label.bottom);
                if (sameRow > 0) {
                    return sameRow;
                }
                int height = Math.max(1, label.bottom - label.top);
                long below = largestNear(lines, label, label.bottom, label.bottom + height * 3 / 2);
                if (below > 0) {
                    return below;
                }
            }
        }
        // shortcut: without a total label, the largest grouped amount wins; a receipt that prints
        // the cash handed over in another column than its label can then be read too high.
        long grouped = 0;
        long plain = 0;
        for (Line line : lines) {
            if (isNotTotal(CategorySuggester.normalize(line.text))) {
                continue;
            }
            for (String token : numbers(line.text)) {
                long value = amount(token);
                if (GROUPED.matcher(stripCents(token)).matches()) {
                    grouped = Math.max(grouped, value);
                } else {
                    plain = Math.max(plain, value);
                }
            }
        }
        return grouped > 0 ? grouped : plain;
    }

    /** The largest amount on the label itself or on lines whose middle lies between {@code from} and {@code to}. */
    private static long largestNear(List<Line> lines, Line label, int from, int to) {
        long best = 0;
        for (Line line : lines) {
            boolean near = line == label || (line.center() >= from && line.center() <= to);
            if (!near || (line != label && isNotTotal(CategorySuggester.normalize(line.text)))) {
                continue;
            }
            for (String token : numbers(line.text)) {
                best = Math.max(best, amount(token));
            }
        }
        return best;
    }

    private static List<String> numbers(String text) {
        List<String> found = new ArrayList<>();
        Matcher matcher = NUMBER.matcher(DATE_OR_TIME.matcher(text).replaceAll(" "));
        while (matcher.find()) {
            found.add(matcher.group());
        }
        return found;
    }

    /**
     * "125.000", "1,250,000", "125.000,00" or "53000" in đồng; 0 for codes, years, phone numbers and
     * the like. Ungrouped numbers need five digits, so a year such as 2026 is never read as money.
     */
    static long amount(String token) {
        String number = stripCents(token);
        String digits;
        if (GROUPED.matcher(number).matches()) {
            digits = number.replaceAll("[.,]", "");
        } else if (number.matches("[1-9]\\d{4,8}")) {
            digits = number;
        } else {
            return 0;
        }
        long value = Long.parseLong(digits);
        return value >= SMALLEST && value <= LARGEST ? value : 0;
    }

    /** Drops ",00" or ".00" at the end unless it is a group of thousands. */
    private static String stripCents(String token) {
        if (GROUPED.matcher(token).matches()) {
            return token;
        }
        Matcher cents = CENTS.matcher(token);
        return cents.matches() ? cents.group(1) : token;
    }

    private static boolean isNotTotal(String normalized) {
        for (String word : NOT_TOTAL_WORDS) {
            if (containsWord(normalized, word)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsWord(String normalized, String phrase) {
        return (" " + normalized + " ").contains(" " + phrase + " ");
    }

    /** The first line near the top with some letters: on most receipts that is the shop. */
    private static String shopName(List<Line> lines) {
        for (Line line : lines) {
            String text = line.text.trim();
            if (CategorySuggester.normalize(text).replaceAll("[^a-z]", "").length() >= 3) {
                return text.length() > NOTE_LENGTH ? text.substring(0, NOTE_LENGTH).trim() : text;
            }
        }
        return "";
    }
}

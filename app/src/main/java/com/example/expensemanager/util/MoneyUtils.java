package com.example.expensemanager.util;

import com.example.expensemanager.R;
import com.example.expensemanager.ExpenseApp;
import androidx.annotation.Nullable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.Collections;
import java.util.Currency;
import java.util.List;

/**
 * Money rules from docs/data-model.md, section 5. Amounts are longs in the smallest unit
 * of their currency; never use double or float for money.
 */
public final class MoneyUtils {
    public static final String VND = "VND";

    /** Unified list of supported ISO 4217 currencies across input, conversion and display. */
    public static final List<String> SUPPORTED_CURRENCIES = Collections.unmodifiableList(
            Arrays.asList(VND, "USD", "EUR", "JPY", "GBP", "KRW", "SGD", "THB"));

    private MoneyUtils() {
    }

    public static int fractionDigits(String currency) {
        if (VND.equals(currency)) {
            return 0;
        }
        return Math.max(0, Currency.getInstance(currency).getDefaultFractionDigits());
    }

    /** Whole đồng typed by the user, or 0 when the text is empty, not a number or too large. */
    public static long parseVnd(String text) {
        return parseAmount(text, VND);
    }

    /**
     * Parses a user-entered positive amount into the smallest unit of {@code currency}, or 0 when
     * empty, negative, malformed, overflowing, or carrying more decimals than the currency allows.
     */
    public static long parseAmount(@Nullable String text, String currency) {
        if (text == null) {
            return 0;
        }
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return 0;
        }
        int digits = fractionDigits(currency);
        if (trimmed.indexOf(',') >= 0 && trimmed.indexOf('.') >= 0) {
            return 0; // reject ambiguous grouping/decimal mixing
        }
        String normalized = digits > 0 ? trimmed.replace(',', '.') : trimmed;
        try {
            BigDecimal value = new BigDecimal(normalized);
            if (value.signum() <= 0) {
                return 0;
            }
            BigDecimal stripped = value.stripTrailingZeros();
            if (stripped.scale() > digits) {
                return 0;
            }
            return value.movePointRight(digits).longValueExact();
        } catch (NumberFormatException | ArithmeticException error) {
            return 0;
        }
    }

    /**
     * Converts an amount to VND, rounding half up.
     *
     * @param amount    amount in the smallest unit of {@code currency} (USD 20.00 is 2000)
     * @param currency  ISO 4217 code
     * @param rateToVnd how many VND one whole unit of {@code currency} is worth, for example "25400"
     */
    public static long toVnd(long amount, String currency, @Nullable String rateToVnd) {
        if (VND.equals(currency)) {
            return amount;
        }
        BigDecimal rate = parsePositiveRate(rateToVnd);
        int digits = fractionDigits(currency);
        return BigDecimal.valueOf(amount)
                .movePointLeft(digits)
                .multiply(rate)
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();
    }

    /**
     * Converts a VND total into {@code displayCurrency} using the current rate (section 5.3).
     * Never falls back to 1 when the rate is missing or invalid.
     */
    public static BigDecimal vndToDisplay(long amountVnd, String displayCurrency, @Nullable String rateToVnd) {
        if (VND.equals(displayCurrency)) {
            return BigDecimal.valueOf(amountVnd);
        }
        BigDecimal rate = parsePositiveRate(rateToVnd);
        int scale = fractionDigits(displayCurrency);
        return BigDecimal.valueOf(amountVnd).divide(rate, scale, RoundingMode.HALF_UP);
    }

    private static BigDecimal parsePositiveRate(@Nullable String rateToVnd) {
        if (rateToVnd == null || rateToVnd.trim().isEmpty()) {
            throw new IllegalArgumentException(ExpenseApp.text(R.string.err_rate_missing));
        }
        BigDecimal rate = new BigDecimal(rateToVnd.trim());
        if (rate.signum() <= 0) {
            throw new IllegalArgumentException(ExpenseApp.text(R.string.err_rate_positive));
        }
        return rate;
    }
}

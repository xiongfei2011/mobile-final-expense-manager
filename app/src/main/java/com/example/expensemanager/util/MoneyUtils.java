package com.example.expensemanager.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;

/**
 * Money rules from docs/data-model.md, section 5. Amounts are longs in the smallest unit
 * of their currency; never use double or float for money.
 */
public final class MoneyUtils {
    public static final String VND = "VND";

    private MoneyUtils() {
    }

    /** Whole đồng typed by the user, or 0 when the text is empty, not a number or too large. */
    public static long parseVnd(String text) {
        try {
            return Long.parseLong(text.trim());
        } catch (NumberFormatException error) {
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
    public static long toVnd(long amount, String currency, String rateToVnd) {
        if (VND.equals(currency)) {
            return amount;
        }
        int digits = Currency.getInstance(currency).getDefaultFractionDigits();
        return BigDecimal.valueOf(amount)
                .movePointLeft(Math.max(digits, 0))
                .multiply(new BigDecimal(rateToVnd))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();
    }
}

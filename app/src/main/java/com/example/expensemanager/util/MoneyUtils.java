package com.example.expensemanager.util;

import com.example.expensemanager.R;
import com.example.expensemanager.ExpenseApp;
import androidx.annotation.Nullable;

import com.example.expensemanager.data.model.ExchangeRateEntity;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.Arrays;
import java.util.Collections;
import java.util.Currency;
import java.util.List;
import java.util.Locale;

public final class MoneyUtils {
    public static final String VND = "VND";
    private static final Locale VIETNAMESE = Locale.forLanguageTag("vi-VN");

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

    public static long parseVnd(String text) {
        return parseAmount(text, VND);
    }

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
            return 0;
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

    public static BigDecimal vndToDisplay(long amountVnd, String displayCurrency, @Nullable String rateToVnd) {
        if (VND.equals(displayCurrency)) {
            return BigDecimal.valueOf(amountVnd);
        }
        BigDecimal rate = parsePositiveRate(rateToVnd);
        int scale = fractionDigits(displayCurrency);
        return BigDecimal.valueOf(amountVnd).divide(rate, scale, RoundingMode.HALF_UP);
    }

    public static String formatVND(long amount) {
        return NumberFormat.getCurrencyInstance(VIETNAMESE).format(amount);
    }

    public static String formatOriginal(long amount, String currency) {
        return formatMajor(BigDecimal.valueOf(amount).movePointLeft(fractionDigits(currency)), currency);
    }

    public static String formatDisplay(long amountVnd, String displayCurrency, @Nullable ExchangeRateEntity rate) {
        try {
            return formatMajor(vndToDisplay(amountVnd, displayCurrency, rate != null ? rate.rateToVnd : null),
                    displayCurrency);
        } catch (IllegalArgumentException noValidRate) {
            return formatVND(amountVnd);
        }
    }

    public static String formatMajor(BigDecimal major, String currency) {
        if (VND.equals(currency)) {
            return formatVND(major.longValue());
        }
        DecimalFormat format = new DecimalFormat(fractionDigits(currency) > 0 ? "#,##0.00" : "#,##0",
                DecimalFormatSymbols.getInstance(VIETNAMESE));
        return format.format(major) + " " + currency;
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

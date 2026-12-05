package com.example.expensemanager.util;

import androidx.annotation.Nullable;

import com.example.expensemanager.data.model.ExchangeRateEntity;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class CurrencyFormatter {
    private static final Locale VIETNAMESE = Locale.forLanguageTag("vi-VN");

    private CurrencyFormatter() {}

    public static String formatVND(long amount) {
        NumberFormat formatter = NumberFormat.getCurrencyInstance(VIETNAMESE);
        return formatter.format(amount);
    }

    /** Formats a stored transaction amount in its original currency (e.g. "20,00 USD" or "120.000 ₫"). */
    public static String formatOriginal(long amount, String currency) {
        if (MoneyUtils.VND.equals(currency)) {
            return formatVND(amount);
        }
        int digits = MoneyUtils.fractionDigits(currency);
        return formatMajor(BigDecimal.valueOf(amount).movePointLeft(digits), currency);
    }

    /**
     * Formats a VND total in {@code displayCurrency} when a valid rate exists; otherwise falls back
     * to VND so missing rates are never treated as 1:1.
     */
    public static String formatDisplay(long amountVnd, String displayCurrency,
                                       @Nullable ExchangeRateEntity rate) {
        if (MoneyUtils.VND.equals(displayCurrency) || rate == null) {
            return formatVND(amountVnd);
        }
        try {
            return formatMajor(MoneyUtils.vndToDisplay(amountVnd, displayCurrency, rate.rateToVnd),
                    displayCurrency);
        } catch (IllegalArgumentException invalid) {
            return formatVND(amountVnd);
        }
    }

    public static String formatMajor(BigDecimal major, String currency) {
        if (MoneyUtils.VND.equals(currency)) {
            return formatVND(major.longValue());
        }
        int digits = MoneyUtils.fractionDigits(currency);
        DecimalFormat format = new DecimalFormat(digits > 0 ? "#,##0.00" : "#,##0",
                DecimalFormatSymbols.getInstance(VIETNAMESE));
        return format.format(major) + " " + currency;
    }

    public static String formatDate(long timestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }
}
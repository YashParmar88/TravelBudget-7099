package com.travelbudget.app.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * TravelBudget - Indian Rupee (₹) Formatting & Paise Conversion Utility
 * Stores money as long paise (100 paise = ₹1) to avoid floating-point errors.
 *
 * @author Yash Parmar
 */
public final class MoneyUtils {

    private MoneyUtils() {
    }

    /**
     * Formats paise into Indian grouping format, e.g. 12458000 -> "₹1,24,580"
     * Shows 2 decimals only if paise remainder exists, e.g. 105050 -> "₹1,050.50"
     */
    public static String format(long paise) {
        boolean isNegative = paise < 0;
        long absPaise = Math.abs(paise);
        long rupees = absPaise / 100L;
        long remPaise = absPaise % 100L;

        String grouped = formatIndianGrouping(rupees);
        String prefix = isNegative ? "−₹" : "₹";

        if (remPaise == 0) {
            return prefix + grouped;
        }
        return prefix + grouped + String.format(Locale.ENGLISH, ".%02d", remPaise);
    }

    /**
     * Formats signed balances for group settlement: "+₹7,925", "−₹5,775", "₹0"
     */
    public static String formatSigned(long paise) {
        if (paise > 0) {
            return "+" + format(paise);
        }
        return format(paise);
    }

    /**
     * Converts user input string (e.g. "850", "850.50", "1,200") into paise.
     * Returns -1 if input is empty or invalid.
     */
    public static long parseToPaise(String rawInput) {
        if (rawInput == null) {
            return -1L;
        }
        String cleaned = rawInput.replace("₹", "")
                .replace(",", "")
                .trim();
        if (cleaned.isEmpty()) {
            return -1L;
        }
        try {
            BigDecimal amount = new BigDecimal(cleaned);
            if (amount.compareTo(BigDecimal.ZERO) < 0) {
                return -1L;
            }
            BigDecimal paiseBd = amount.multiply(BigDecimal.valueOf(100))
                    .setScale(0, RoundingMode.HALF_UP);
            return paiseBd.longValueExact();
        } catch (Exception e) {
            return -1L;
        }
    }

    /**
     * Converts paise to clean editable string without ₹/commas, e.g. 85000 -> "850"
     */
    public static String paiseToInputString(long paise) {
        long absPaise = Math.abs(paise);
        long rupees = absPaise / 100L;
        long remPaise = absPaise % 100L;
        if (remPaise == 0) {
            return String.valueOf(rupees);
        }
        return rupees + String.format(Locale.ENGLISH, ".%02d", remPaise);
    }

    private static String formatIndianGrouping(long number) {
        String s = String.valueOf(number);
        int len = s.length();
        if (len <= 3) {
            return s;
        }
        String lastThree = s.substring(len - 3);
        String remaining = s.substring(0, len - 3);

        StringBuilder sb = new StringBuilder();
        int remLen = remaining.length();
        for (int i = 0; i < remLen; i++) {
            sb.append(remaining.charAt(i));
            int posFromRight = remLen - 1 - i;
            if (posFromRight > 0 && posFromRight % 2 == 0) {
                sb.append(',');
            }
        }
        sb.append(',').append(lastThree);
        return sb.toString();
    }
}
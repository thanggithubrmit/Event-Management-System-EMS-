package com.group3.ems.utils;

/**
 * @author group3
 */

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Formats prices for display (single currency).
 *
 * Rules:
 * - "FREE" if price == 0
 * - Otherwise, "$" + amount with 2 decimals (HALF_UP)
 */
public final class PriceFormatter {

    private static final String CURRENCY_SYMBOL = "$";

    private PriceFormatter() {
    }

    public static String format(BigDecimal price) {
        BigDecimal p = normalize(price);
        if (p.compareTo(BigDecimal.ZERO) == 0) {
            return "FREE";
        }
        return CURRENCY_SYMBOL + p.toPlainString();
    }

    public static String formatWithCurrency(BigDecimal price) {
        return format(price);
    }

    private static BigDecimal normalize(BigDecimal price) {
        BigDecimal p = price != null ? price : BigDecimal.ZERO;
        if (p.compareTo(BigDecimal.ZERO) < 0) {
            p = BigDecimal.ZERO;
        }
        return p.setScale(2, RoundingMode.HALF_UP);
    }
}



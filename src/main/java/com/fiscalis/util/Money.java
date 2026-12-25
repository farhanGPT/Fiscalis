package com.fiscalis.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;

/** Money helpers. Money is always BigDecimal with scale 2 and HALF_UP rounding. */
public final class Money {

    public static final BigDecimal ZERO = scale(BigDecimal.ZERO);
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private Money() { }

    public static BigDecimal scale(BigDecimal value) {
        if (value == null) {
            return null;
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal of(long rupees) {
        return scale(BigDecimal.valueOf(rupees));
    }

    /** value * percent / 100, rounded to paisa. */
    public static BigDecimal percentOf(BigDecimal value, BigDecimal percent) {
        return scale(value.multiply(percent).divide(HUNDRED, 10, RoundingMode.HALF_UP));
    }

    /**
     * Parses user text like "1,234,567" or "1234.5". Returns null for blank text.
     * Throws NumberFormatException for anything that is not a number.
     */
    public static BigDecimal parse(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String cleaned = text.replace(",", "").replace("PKR", "").trim();
        return scale(new BigDecimal(cleaned));
    }

    /** "1,234,567" (no decimals when the paisa part is zero, otherwise "1,234,567.50"). */
    public static String format(BigDecimal value) {
        if (value == null) {
            return "-";
        }
        BigDecimal scaled = scale(value);
        boolean whole = scaled.remainder(BigDecimal.ONE).compareTo(BigDecimal.ZERO) == 0;
        DecimalFormat df = new DecimalFormat(whole ? "#,##0" : "#,##0.00");
        return df.format(scaled);
    }

    public static String formatPkr(BigDecimal value) {
        if (value == null) {
            return "-";
        }
        if (value.signum() < 0) {
            return "-PKR " + format(value.negate());
        }
        return "PKR " + format(value);
    }

    /** "+PKR 500,000", "-PKR 20,000" or "PKR 0" (used for the wealth gap). */
    public static String formatSignedPkr(BigDecimal value) {
        if (value == null) {
            return "-";
        }
        if (value.signum() > 0) {
            return "+PKR " + format(value);
        }
        return formatPkr(value);
    }

    public static boolean isZero(BigDecimal value) {
        return value != null && value.compareTo(BigDecimal.ZERO) == 0;
    }

    public static boolean isPositive(BigDecimal value) {
        return value != null && value.compareTo(BigDecimal.ZERO) > 0;
    }

    public static BigDecimal orZero(BigDecimal value) {
        return value == null ? ZERO : value;
    }
}

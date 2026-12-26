package com.autocare360.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class MoneyUtil {
    public static final BigDecimal HUNDRED = new BigDecimal("100");
    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private MoneyUtil() {}

    public static BigDecimal scale(BigDecimal value) {
        if (value == null) return ZERO;
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal lineSubtotal(BigDecimal unitPrice, int quantity) {
        return scale(scale(unitPrice).multiply(BigDecimal.valueOf(quantity)));
    }

    public static BigDecimal taxOf(BigDecimal taxableAmount, BigDecimal taxRatePercent) {
        if (taxableAmount == null || taxRatePercent == null) return ZERO;
        return taxableAmount.multiply(taxRatePercent).divide(HUNDRED, 2, RoundingMode.HALF_UP);
    }

    public static String normalizeRegistration(String raw) {
        if (raw == null) return "";
        return raw.trim().toUpperCase().replaceAll("\\s+", "");
    }
}

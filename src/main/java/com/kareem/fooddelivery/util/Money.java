package com.kareem.fooddelivery.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Utility methods for consistent monetary rounding. */
public final class Money {
    private Money() { }

    /** All money is rounded to 2 decimals, HALF_UP. */
    public static BigDecimal round(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}

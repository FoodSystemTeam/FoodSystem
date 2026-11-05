package com.kareem.fooddelivery.strategy.pricing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PeakHourPricingStrategyTest {
    private final PeakHourPricingStrategy strategy = new PeakHourPricingStrategy();

    @Test
    void reportsPeakHourStrategyName() {
        assertEquals("PEAK_HOUR", strategy.getName());
    }

    @Test
    void keepsZeroDeliveryFeeAtZero() {
        assertEquals(new BigDecimal("0.000"),
                strategy.adjustDeliveryFee(new BigDecimal("0.00")));
    }

    @Test
    void multipliesDecimalDeliveryFeeByOneAndAHalf() {
        assertEquals(new BigDecimal("3.750"),
                strategy.adjustDeliveryFee(new BigDecimal("2.50")));
    }

    @Test
    void preservesExactProductAtCurrencyRoundingBoundary() {
        assertEquals(new BigDecimal("1.515"),
                strategy.adjustDeliveryFee(new BigDecimal("1.01")));
    }

    @Test
    void appliesNoDiscountToItemSubtotal() {
        assertEquals(BigDecimal.ZERO,
                strategy.calculateDiscount(new BigDecimal("27.35")));
    }
}

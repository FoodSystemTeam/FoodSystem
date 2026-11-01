package com.kareem.fooddelivery.strategy.pricing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class NormalPricingStrategyTest {
    private final NormalPricingStrategy strategy = new NormalPricingStrategy();

    @Test
    void reportsNormalStrategyName() {
        assertEquals("NORMAL", strategy.getName());
    }

    @Test
    void leavesZeroDeliveryFeeUnchanged() {
        BigDecimal zeroFee = new BigDecimal("0.00");

        assertEquals(zeroFee, strategy.adjustDeliveryFee(zeroFee));
    }

    @Test
    void leavesDecimalDeliveryFeeUnchanged() {
        BigDecimal fee = new BigDecimal("3.275");

        assertEquals(fee, strategy.adjustDeliveryFee(fee));
    }

    @Test
    void appliesNoDiscountToZeroOrDecimalItemSubtotals() {
        assertEquals(BigDecimal.ZERO, strategy.calculateDiscount(BigDecimal.ZERO));
        assertEquals(BigDecimal.ZERO, strategy.calculateDiscount(new BigDecimal("27.35")));
    }
}

package com.kareem.fooddelivery.strategy.pricing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ExpressPricingStrategyTest {
    private final ExpressPricingStrategy strategy = new ExpressPricingStrategy();

    @Test
    void reportsExpressStrategyName() {
        assertEquals("EXPRESS", strategy.getName());
    }

    @Test
    void doublesZeroDeliveryFee() {
        assertEquals(new BigDecimal("0.00"),
                strategy.adjustDeliveryFee(new BigDecimal("0.00")));
    }

    @Test
    void doublesRepresentativeDecimalDeliveryFee() {
        assertEquals(new BigDecimal("6.50"),
                strategy.adjustDeliveryFee(new BigDecimal("3.25")));
    }

    @Test
    void preservesExactProductAtCurrencyRoundingBoundary() {
        assertEquals(new BigDecimal("2.010"),
                strategy.adjustDeliveryFee(new BigDecimal("1.005")));
    }

    @Test
    void appliesNoDiscountToItemSubtotal() {
        assertEquals(BigDecimal.ZERO,
                strategy.calculateDiscount(new BigDecimal("27.35")));
    }
}

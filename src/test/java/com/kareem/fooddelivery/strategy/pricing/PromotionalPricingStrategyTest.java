package com.kareem.fooddelivery.strategy.pricing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PromotionalPricingStrategyTest {
    @Test
    void acceptsZeroPercentAndCalculatesNoDiscount() {
        PromotionalPricingStrategy strategy = new PromotionalPricingStrategy(0);

        assertEquals("PROMOTIONAL(0%)", strategy.getName());
        assertEquals(new BigDecimal("0.00"),
                strategy.calculateDiscount(new BigDecimal("123.45")));
    }

    @Test
    void acceptsOneHundredPercentAndDiscountsTheFullItemSubtotal() {
        PromotionalPricingStrategy strategy = new PromotionalPricingStrategy(100);

        assertEquals("PROMOTIONAL(100%)", strategy.getName());
        assertEquals(new BigDecimal("123.45"),
                strategy.calculateDiscount(new BigDecimal("123.45")));
    }

    @Test
    void calculatesIntermediatePercentageDiscountOnItemSubtotal() {
        PromotionalPricingStrategy strategy = new PromotionalPricingStrategy(10);

        assertEquals("PROMOTIONAL(10%)", strategy.getName());
        assertEquals(new BigDecimal("10.00"),
                strategy.calculateDiscount(new BigDecimal("100.00")));
    }

    @Test
    void roundsDiscountHalfUpToTwoDecimalPlaces() {
        PromotionalPricingStrategy strategy = new PromotionalPricingStrategy(10);

        assertEquals(new BigDecimal("1.01"),
                strategy.calculateDiscount(new BigDecimal("10.05")));
    }

    @Test
    void doesNotAdjustDeliveryFee() {
        PromotionalPricingStrategy strategy = new PromotionalPricingStrategy(25);
        BigDecimal deliveryFee = new BigDecimal("4.37");

        assertEquals(deliveryFee, strategy.adjustDeliveryFee(deliveryFee));
    }

    @Test
    void acceptsExactPercentageBoundaries() {
        assertEquals(new BigDecimal("0.00"),
                new PromotionalPricingStrategy(0).calculateDiscount(new BigDecimal("1.00")));
        assertEquals(new BigDecimal("1.00"),
                new PromotionalPricingStrategy(100).calculateDiscount(new BigDecimal("1.00")));
    }

    @Test
    void rejectsPercentageBelowZero() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new PromotionalPricingStrategy(-1));

        assertEquals("Discount percent must be between 0 and 100", exception.getMessage());
    }

    @Test
    void rejectsPercentageAboveOneHundred() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new PromotionalPricingStrategy(101));

        assertEquals("Discount percent must be between 0 and 100", exception.getMessage());
    }
}

package com.kareem.fooddelivery.strategy.pricing;

import java.math.BigDecimal;

/** Delivery fee x 2 (priority handling). */
public class ExpressPricingStrategy implements PricingStrategy {
    private static final BigDecimal MULTIPLIER = new BigDecimal("2");

    @Override
    public String getName() { return "EXPRESS"; }

    @Override
    public BigDecimal adjustDeliveryFee(BigDecimal baseFee) {
        return baseFee.multiply(MULTIPLIER);
    }
}

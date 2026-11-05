package com.kareem.fooddelivery.strategy.pricing;

import java.math.BigDecimal;

/** Delivery fee x 1.5. */
public class PeakHourPricingStrategy implements PricingStrategy {
    private static final BigDecimal MULTIPLIER = new BigDecimal("1.5");

    @Override
    public String getName() { return "PEAK_HOUR"; }

    @Override
    public BigDecimal adjustDeliveryFee(BigDecimal baseFee) {
        return baseFee.multiply(MULTIPLIER);
    }
}

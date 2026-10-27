package com.kareem.fooddelivery.strategy.pricing;

import java.math.BigDecimal;

/** Strategy pattern: final = itemsTotal + adjustDeliveryFee(baseFee) - calculateDiscount(itemsTotal). */
public interface PricingStrategy {
    String getName();

    default BigDecimal adjustDeliveryFee(BigDecimal baseFee) {
        return baseFee;
    }

    default BigDecimal calculateDiscount(BigDecimal itemsTotal) {
        return BigDecimal.ZERO;
    }
}

package com.kareem.fooddelivery.strategy.pricing;

import java.math.BigDecimal;

/** Strategy pattern: final = itemsTotal + adjustDeliveryFee(baseFee) - calculateDiscount(itemsTotal). */
public interface PricingStrategy {
    /** Returns the display name identifying this pricing strategy.
     * @return pricing strategy name
     */
    String getName();

    /**
     * Adjusts the base delivery fee.
     *
     * @param baseFee unadjusted delivery fee
     * @return adjusted delivery fee; the default implementation returns {@code baseFee}
     */
    default BigDecimal adjustDeliveryFee(BigDecimal baseFee) {
        return baseFee;
    }

    /**
     * Calculates a discount on the item subtotal.
     *
     * @param itemsTotal subtotal of order items
     * @return discount amount; the default implementation returns zero
     */
    default BigDecimal calculateDiscount(BigDecimal itemsTotal) {
        return BigDecimal.ZERO;
    }
}

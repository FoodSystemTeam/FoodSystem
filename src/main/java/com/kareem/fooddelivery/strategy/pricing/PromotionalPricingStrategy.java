package com.kareem.fooddelivery.strategy.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Percentage discount on the items total (delivery fee unchanged). */
public class PromotionalPricingStrategy implements PricingStrategy {
    private final BigDecimal percent;

    /**
     * Creates a promotional pricing strategy.
     *
     * @param percent discount percentage from zero through one hundred
     * @throws IllegalArgumentException if the percentage is outside the range zero through one hundred
     */
    public PromotionalPricingStrategy(int percent) {
        if (percent < 0 || percent > 100) {
            throw new IllegalArgumentException("Discount percent must be between 0 and 100");
        }
        this.percent = BigDecimal.valueOf(percent);
    }

    @Override
    public String getName() { return "PROMOTIONAL(" + percent + "%)"; }

    @Override
    public BigDecimal calculateDiscount(BigDecimal itemsTotal) {
        return itemsTotal.multiply(percent).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }
}

package com.kareem.fooddelivery.strategy.pricing;

import java.math.BigDecimal;

/** Computes a delivery fee from trip distance. */
public interface DeliveryPricingStrategy {
    /**
     * Calculates a delivery fee for a trip distance.
     *
     * @param distanceKm trip distance in kilometres
     * @return calculated delivery fee
     */
    BigDecimal calculate(double distanceKm);
}

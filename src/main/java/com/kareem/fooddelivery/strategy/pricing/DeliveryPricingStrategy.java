package com.kareem.fooddelivery.strategy.pricing;

import java.math.BigDecimal;

/** Computes a delivery fee from trip distance. */
public interface DeliveryPricingStrategy {
    BigDecimal calculate(double distanceKm);
}

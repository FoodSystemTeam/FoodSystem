package com.kareem.fooddelivery.service;

import com.kareem.fooddelivery.util.Money;
import com.kareem.fooddelivery.strategy.pricing.DeliveryPricingStrategy;
import java.math.BigDecimal;

/** US4.2 - fee = base fee + per-km rate x distance. Defaults: 2.00 + 1.00/km. */
public class DeliveryFeeCalculator implements DeliveryPricingStrategy {
    private final BigDecimal baseFee;
    private final BigDecimal perKm;

    public DeliveryFeeCalculator() {
        this(new BigDecimal("2.00"), new BigDecimal("1.00"));
    }

    public DeliveryFeeCalculator(BigDecimal baseFee, BigDecimal perKm) {
        this.baseFee = baseFee;
        this.perKm = perKm;
    }

    public BigDecimal calculate(double distanceKm) {
        if (distanceKm < 0) {
            throw new IllegalArgumentException("Distance cannot be negative");
        }
        return Money.round(baseFee.add(perKm.multiply(BigDecimal.valueOf(distanceKm))));
    }
}

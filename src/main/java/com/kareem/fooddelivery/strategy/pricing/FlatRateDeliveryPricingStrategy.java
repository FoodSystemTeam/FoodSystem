package com.kareem.fooddelivery.strategy.pricing;

import com.kareem.fooddelivery.util.Money;
import java.math.BigDecimal;
import java.util.Objects;

/** Charges the same fee for every nonnegative finite trip distance. */
public class FlatRateDeliveryPricingStrategy implements DeliveryPricingStrategy {
    private final BigDecimal fee;

    /**
     * Creates a strategy that charges the same fee for every trip.
     *
     * @param fee delivery fee
     * @throws NullPointerException if {@code fee} is {@code null}
     * @throws IllegalArgumentException if {@code fee} is negative
     */
    public FlatRateDeliveryPricingStrategy(BigDecimal fee) {
        this.fee = Money.round(Objects.requireNonNull(fee, "fee"));
        if (fee.signum() < 0) {
            throw new IllegalArgumentException("Fee cannot be negative");
        }
    }

    @Override
    public BigDecimal calculate(double distanceKm) {
        if (!Double.isFinite(distanceKm) || distanceKm < 0) {
            throw new IllegalArgumentException("Distance must be finite and nonnegative");
        }
        return fee;
    }
}

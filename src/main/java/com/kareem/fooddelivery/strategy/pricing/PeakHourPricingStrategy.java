package com.kareem.fooddelivery.strategy.pricing;

import java.math.BigDecimal;
import java.time.LocalTime;
import com.kareem.fooddelivery.util.TimeProvider;

/** Delivery fee x 1.5. */
public class PeakHourPricingStrategy implements PricingStrategy {
    private static final BigDecimal DEFAULT_MULTIPLIER = new BigDecimal("1.5");
    private final TimeProvider timeProvider;
    private final LocalTime peakStart;
    private final LocalTime peakEnd;
    private final BigDecimal multiplier;

    /** Legacy policy: every calculation receives the peak multiplier. */
    public PeakHourPricingStrategy() {
        this.timeProvider = null;
        this.peakStart = null;
        this.peakEnd = null;
        this.multiplier = DEFAULT_MULTIPLIER;
    }

    public PeakHourPricingStrategy(TimeProvider timeProvider, LocalTime peakStart,
                                    LocalTime peakEnd, BigDecimal multiplier) {
        this.timeProvider = java.util.Objects.requireNonNull(timeProvider, "timeProvider");
        this.peakStart = java.util.Objects.requireNonNull(peakStart, "peakStart");
        this.peakEnd = java.util.Objects.requireNonNull(peakEnd, "peakEnd");
        this.multiplier = java.util.Objects.requireNonNull(multiplier, "multiplier");
        if (multiplier.signum() < 0) {
            throw new IllegalArgumentException("Multiplier cannot be negative");
        }
    }

    @Override
    public String getName() { return "PEAK_HOUR"; }

    @Override
    public BigDecimal adjustDeliveryFee(BigDecimal baseFee) {
        if (timeProvider == null) {
            return baseFee.multiply(multiplier);
        }
        LocalTime now = timeProvider.now().toLocalTime();
        boolean peak = peakStart.equals(peakEnd) || (peakStart.isBefore(peakEnd)
                ? !now.isBefore(peakStart) && now.isBefore(peakEnd)
                : !now.isBefore(peakStart) || now.isBefore(peakEnd));
        return peak ? baseFee.multiply(multiplier) : baseFee;
    }
}

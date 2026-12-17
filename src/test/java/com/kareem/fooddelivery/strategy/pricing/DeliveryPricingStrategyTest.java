package com.kareem.fooddelivery.strategy.pricing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.kareem.fooddelivery.service.DeliveryFeeCalculator;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DeliveryPricingStrategyTest {
    @Test
    void flatRateReturnsConfiguredFeeAtZeroDistance() {
        DeliveryPricingStrategy strategy =
                new FlatRateDeliveryPricingStrategy(new BigDecimal("4.50"));

        assertEquals(new BigDecimal("4.50"), strategy.calculate(0.0));
    }

    @Test
    void flatRateReturnsConfiguredFeeAtPositiveAndLongDistance() {
        DeliveryPricingStrategy strategy =
                new FlatRateDeliveryPricingStrategy(new BigDecimal("4.50"));

        assertEquals(new BigDecimal("4.50"), strategy.calculate(0.001));
        assertEquals(new BigDecimal("4.50"), strategy.calculate(1000.0));
    }

    @Test
    void flatRateAcceptsZeroFee() {
        DeliveryPricingStrategy strategy =
                new FlatRateDeliveryPricingStrategy(BigDecimal.ZERO);

        assertEquals(new BigDecimal("0.00"), strategy.calculate(12.5));
    }

    @ParameterizedTest
    @CsvSource({
            "3.25, 3.25",
            "3.245, 3.25",
            "3.244, 3.24",
            "-0.0, 0.00"
    })
    void flatRateRoundsFeeWithHalfUpAndPreservesNegativeZeroAsZero(
            String fee, String expected) {
        FlatRateDeliveryPricingStrategy strategy =
                new FlatRateDeliveryPricingStrategy(new BigDecimal(fee));

        assertEquals(new BigDecimal(expected), strategy.calculate(1.0));
    }

    @Test
    void flatRateRejectsNegativeConfiguredFee() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new FlatRateDeliveryPricingStrategy(new BigDecimal("-0.01")));

        assertEquals("Fee cannot be negative", exception.getMessage());
    }

    @Test
    void flatRateRejectsNullConfiguredFee() {
        assertThrows(NullPointerException.class,
                () -> new FlatRateDeliveryPricingStrategy(null));
    }

    @ParameterizedTest
    @CsvSource({
            "-0.001",
            "-100.0"
    })
    void flatRateRejectsNegativeDistance(String distance) {
        FlatRateDeliveryPricingStrategy strategy =
                new FlatRateDeliveryPricingStrategy(new BigDecimal("4.50"));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> strategy.calculate(Double.parseDouble(distance)));

        assertEquals("Distance must be finite and nonnegative", exception.getMessage());
    }

    @ParameterizedTest
    @CsvSource({
            "NaN",
            "Infinity"
    })
    void flatRateRejectsNonFiniteDistance(String distance) {
        FlatRateDeliveryPricingStrategy strategy =
                new FlatRateDeliveryPricingStrategy(new BigDecimal("4.50"));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> strategy.calculate(Double.parseDouble(distance)));

        assertEquals("Distance must be finite and nonnegative", exception.getMessage());
    }

    @Test
    void flatRateRejectsNegativeInfinity() {
        FlatRateDeliveryPricingStrategy strategy =
                new FlatRateDeliveryPricingStrategy(new BigDecimal("4.50"));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> strategy.calculate(Double.NEGATIVE_INFINITY));

        assertEquals("Distance must be finite and nonnegative", exception.getMessage());
    }

    @Test
    void flatRateAndDeliveryFeeCalculatorBothImplementDeliveryPricingStrategy() {
        DeliveryPricingStrategy flat =
                new FlatRateDeliveryPricingStrategy(new BigDecimal("2.00"));
        DeliveryPricingStrategy distanceBased = new DeliveryFeeCalculator();

        assertInstanceOf(DeliveryPricingStrategy.class, flat);
        assertInstanceOf(DeliveryPricingStrategy.class, distanceBased);
    }

    @Test
    void flatRateIsIndependentOfDistanceUnlikeDistanceBasedCalculator() {
        DeliveryPricingStrategy flat =
                new FlatRateDeliveryPricingStrategy(new BigDecimal("2.50"));
        DeliveryPricingStrategy distanceBased = new DeliveryFeeCalculator();

        assertEquals(new BigDecimal("2.50"), flat.calculate(0.0));
        assertEquals(new BigDecimal("2.50"), flat.calculate(10.0));
        assertEquals(new BigDecimal("2.00"), distanceBased.calculate(0.0));
        assertEquals(new BigDecimal("12.00"), distanceBased.calculate(10.0));
    }

    @Test
    void flatRateUsesSameTwoDecimalHalfUpMoneyConvention() {
        FlatRateDeliveryPricingStrategy strategy =
                new FlatRateDeliveryPricingStrategy(new BigDecimal("1.005"));

        assertEquals(new BigDecimal("1.01"), strategy.calculate(0.0));
    }
}

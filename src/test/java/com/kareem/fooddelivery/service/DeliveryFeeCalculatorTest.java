package com.kareem.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DeliveryFeeCalculatorTest {
    @Test
    void defaultConfigurationReturnsBaseFeeAtZeroDistance() {
        assertEquals(new BigDecimal("2.00"), new DeliveryFeeCalculator().calculate(0.0));
    }

    @Test
    void defaultConfigurationAddsPerKilometreRateForPositiveDistance() {
        assertEquals(new BigDecimal("3.50"), new DeliveryFeeCalculator().calculate(1.5));
    }

    @Test
    void customConfigurationUsesBaseFeeAndPerKilometreRate() {
        DeliveryFeeCalculator calculator =
                new DeliveryFeeCalculator(new BigDecimal("3.25"), new BigDecimal("0.75"));

        assertEquals(new BigDecimal("5.05"), calculator.calculate(2.4));
    }

    @ParameterizedTest
    @CsvSource({
        "0.004, 2.00",
        "0.005, 2.01"
    })
    void roundsCalculatedFeeAtTheHalfCentBoundary(String distance, String expected) {
        assertEquals(new BigDecimal(expected), new DeliveryFeeCalculator().calculate(Double.parseDouble(distance)));
    }

    @ParameterizedTest
    @CsvSource({
        "-0.001",
        "-100.0"
    })
    void rejectsNegativeDistance(String distance) {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new DeliveryFeeCalculator().calculate(Double.parseDouble(distance)));

        assertEquals("Distance cannot be negative", exception.getMessage());
    }

    @Test
    void treatsNegativeZeroDistanceAsZero() {
        assertEquals(new BigDecimal("2.00"), new DeliveryFeeCalculator().calculate(-0.0));
    }

    @ParameterizedTest
    @CsvSource({
        "NaN",
        "Infinity"
    })
    void nonFinitePositiveOrUnorderedDistanceCurrentlyThrowsNumberFormatException(String distance) {
        assertThrows(NumberFormatException.class,
                () -> new DeliveryFeeCalculator().calculate(Double.parseDouble(distance)));
    }

    @Test
    void negativeInfinityIsRejectedAsNegativeDistance() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new DeliveryFeeCalculator().calculate(Double.NEGATIVE_INFINITY));

        assertEquals("Distance cannot be negative", exception.getMessage());
    }

    @Test
    void acceptsNegativeFeeConfigurationAndReturnsItsArithmeticResult() {
        DeliveryFeeCalculator calculator =
                new DeliveryFeeCalculator(new BigDecimal("-1.25"), new BigDecimal("-0.50"));

        assertEquals(new BigDecimal("-2.25"), calculator.calculate(2.0));
    }

    @Test
    void nullFeeConfigurationCurrentlyThrowsNullPointerExceptionWhenCalculated() {
        DeliveryFeeCalculator calculator = new DeliveryFeeCalculator(null, BigDecimal.ONE);

        assertThrows(NullPointerException.class, () -> calculator.calculate(0.0));
    }
}

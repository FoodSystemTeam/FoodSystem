package com.kareem.fooddelivery.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MoneyTest {
    @Test
    void roundReturnsPositiveAmountsWithExactlyTwoDecimalPlaces() {
        assertEquals(new BigDecimal("12.30"), Money.round(new BigDecimal("12.3")));
    }

    @Test
    void roundReturnsZeroWithExactlyTwoDecimalPlaces() {
        assertEquals(new BigDecimal("0.00"), Money.round(BigDecimal.ZERO));
    }

    @Test
    void roundReturnsNegativeAmountsWithExactlyTwoDecimalPlaces() {
        assertEquals(new BigDecimal("-12.30"), Money.round(new BigDecimal("-12.3")));
    }

    @ParameterizedTest
    @CsvSource({
        "1.005, 1.01",
        "-1.005, -1.01"
    })
    void roundUsesHalfUpAtPositiveAndNegativeTies(String value, String expected) {
        assertEquals(new BigDecimal(expected), Money.round(new BigDecimal(value)));
    }

    @ParameterizedTest
    @CsvSource({
        "1.004, 1.00",
        "1.005, 1.01",
        "-1.004, -1.00",
        "-1.005, -1.01"
    })
    void roundHandlesValuesAroundTheHalfCentBoundary(String value, String expected) {
        assertEquals(new BigDecimal(expected), Money.round(new BigDecimal(value)));
    }

    @Test
    void roundPreservesPrecisionForLargeAmounts() {
        assertEquals(new BigDecimal("12345678901234567890.13"),
                Money.round(new BigDecimal("12345678901234567890.125")));
    }

    @Test
    void nullInputCurrentlyThrowsNullPointerException() {
        assertThrows(NullPointerException.class, () -> Money.round(null));
    }
}

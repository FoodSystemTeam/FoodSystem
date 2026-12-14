package com.kareem.fooddelivery.strategy.discount;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DiscountStrategyTest {
    @Test
    void noDiscountAlwaysReturnsZero() {
        DiscountStrategy strategy = new NoDiscountStrategy();

        assertEquals(new BigDecimal("0"), strategy.calculateDiscount(new BigDecimal("100.00")));
        assertEquals(new BigDecimal("0"), strategy.calculateDiscount(BigDecimal.ZERO));
    }

    @Test
    void noDiscountHandlesNegativeSubtotalWithoutChangingItsValue() {
        assertEquals(new BigDecimal("0"),
                new NoDiscountStrategy().calculateDiscount(new BigDecimal("-10.00")));
    }

    @ParameterizedTest
    @CsvSource({
            "0, 100.00, 0.00",
            "100, 100.00, 100.00",
            "10, 100.00, 10.00",
            "33.33, 10.05, 3.35"
    })
    void percentageDiscountSupportsBoundariesAndDecimalPrecision(
            String percent, String subtotal, String expected) {
        DiscountStrategy strategy =
                new PercentageDiscountStrategy(new BigDecimal(percent));

        assertEquals(new BigDecimal(expected),
                strategy.calculateDiscount(new BigDecimal(subtotal)));
    }

    @Test
    void percentageDiscountRoundsHalfUp() {
        DiscountStrategy strategy =
                new PercentageDiscountStrategy(new BigDecimal("10"));

        assertEquals(new BigDecimal("1.01"),
                strategy.calculateDiscount(new BigDecimal("10.05")));
    }

    @Test
    void percentageDiscountAtZeroReturnsZero() {
        DiscountStrategy strategy =
                new PercentageDiscountStrategy(BigDecimal.ZERO);

        assertEquals(new BigDecimal("0.00"),
                strategy.calculateDiscount(new BigDecimal("12.34")));
    }

    @Test
    void percentageDiscountAtOneHundredReturnsTheFullSubtotal() {
        DiscountStrategy strategy =
                new PercentageDiscountStrategy(new BigDecimal("100"));

        assertEquals(new BigDecimal("12.34"),
                strategy.calculateDiscount(new BigDecimal("12.34")));
    }

    @Test
    void percentageDiscountRejectsNegativeRate() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new PercentageDiscountStrategy(new BigDecimal("-0.01")));

        assertEquals("Percentage must be between 0 and 100", exception.getMessage());
    }

    @Test
    void percentageDiscountRejectsRateAboveOneHundred() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new PercentageDiscountStrategy(new BigDecimal("100.01")));

        assertEquals("Percentage must be between 0 and 100", exception.getMessage());
    }

    @Test
    void percentageDiscountRejectsNullRate() {
        assertThrows(NullPointerException.class,
                () -> new PercentageDiscountStrategy(null));
    }

    @Test
    void percentageDiscountRejectsNullSubtotalThroughMoneyRounding() {
        DiscountStrategy strategy =
                new PercentageDiscountStrategy(new BigDecimal("10"));

        assertThrows(NullPointerException.class, () -> strategy.calculateDiscount(null));
    }

    @Test
    void percentageDiscountDoesNotClampNegativeSubtotalAndCanReturnNegativeDiscount() {
        DiscountStrategy strategy =
                new PercentageDiscountStrategy(new BigDecimal("50"));

        assertEquals(new BigDecimal("-5.00"),
                strategy.calculateDiscount(new BigDecimal("-10.00")));
    }

    @Test
    void fixedAmountDiscountReturnsTheConfiguredAmountBelowSubtotal() {
        DiscountStrategy strategy =
                new FixedAmountDiscountStrategy(new BigDecimal("3.25"));

        assertEquals(new BigDecimal("3.25"),
                strategy.calculateDiscount(new BigDecimal("10.00")));
    }

    @Test
    void fixedAmountDiscountIsCappedAtSubtotal() {
        DiscountStrategy strategy =
                new FixedAmountDiscountStrategy(new BigDecimal("15.00"));

        assertEquals(new BigDecimal("10.00"),
                strategy.calculateDiscount(new BigDecimal("10.00")));
        assertEquals(new BigDecimal("8.25"),
                strategy.calculateDiscount(new BigDecimal("8.25")));
    }

    @Test
    void fixedAmountDiscountRoundsConfiguredAmountWithHalfUp() {
        DiscountStrategy strategy =
                new FixedAmountDiscountStrategy(new BigDecimal("1.005"));

        assertEquals(new BigDecimal("1.01"),
                strategy.calculateDiscount(new BigDecimal("10.00")));
    }

    @Test
    void fixedAmountDiscountReturnsZeroForZeroAndNegativeSubtotals() {
        DiscountStrategy zeroSubtotal =
                new FixedAmountDiscountStrategy(new BigDecimal("5.00"));

        assertEquals(new BigDecimal("0.00"),
                zeroSubtotal.calculateDiscount(BigDecimal.ZERO));
        assertEquals(new BigDecimal("0.00"),
                zeroSubtotal.calculateDiscount(new BigDecimal("-10.00")));
    }

    @Test
    void fixedAmountDiscountAcceptsZeroAmount() {
        DiscountStrategy strategy =
                new FixedAmountDiscountStrategy(BigDecimal.ZERO);

        assertEquals(new BigDecimal("0.00"),
                strategy.calculateDiscount(new BigDecimal("10.00")));
    }

    @Test
    void fixedAmountDiscountRejectsNegativeAmount() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new FixedAmountDiscountStrategy(new BigDecimal("-0.01")));

        assertEquals("Discount cannot be negative", exception.getMessage());
    }

    @Test
    void fixedAmountDiscountRejectsNullAmount() {
        assertThrows(NullPointerException.class,
                () -> new FixedAmountDiscountStrategy(null));
    }

    @Test
    void fixedAmountDiscountRejectsNullSubtotalThroughMoneyRounding() {
        DiscountStrategy strategy =
                new FixedAmountDiscountStrategy(new BigDecimal("5.00"));

        assertThrows(NullPointerException.class, () -> strategy.calculateDiscount(null));
    }
}

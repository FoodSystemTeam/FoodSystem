package com.kareem.fooddelivery.strategy.discount;

import com.kareem.fooddelivery.util.Money;
import java.math.BigDecimal;
import java.util.Objects;

/** Discounts a percentage from zero to one hundred of the item subtotal. */
public class PercentageDiscountStrategy implements DiscountStrategy {
    private final BigDecimal percent;

    public PercentageDiscountStrategy(BigDecimal percent) {
        this.percent = Objects.requireNonNull(percent, "percent");
        if (percent.signum() < 0 || percent.compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException("Percentage must be between 0 and 100");
        }
    }

    @Override
    public BigDecimal calculateDiscount(BigDecimal itemsSubtotal) {
        BigDecimal nonnegativeSubtotal = itemsSubtotal.max(BigDecimal.ZERO);
        return Money.round(nonnegativeSubtotal.multiply(percent).divide(new BigDecimal("100")));
    }
}

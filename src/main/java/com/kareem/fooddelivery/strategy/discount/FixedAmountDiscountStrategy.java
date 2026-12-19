package com.kareem.fooddelivery.strategy.discount;

import com.kareem.fooddelivery.util.Money;
import java.math.BigDecimal;
import java.util.Objects;

/** Discounts a fixed amount, capped at the item subtotal. */
public class FixedAmountDiscountStrategy implements DiscountStrategy {
    private final BigDecimal amount;

    /**
     * Creates a strategy that applies a fixed discount, capped at the item subtotal.
     *
     * @param amount fixed discount amount
     * @throws IllegalArgumentException if the amount is negative
     */
    public FixedAmountDiscountStrategy(BigDecimal amount) {
        this.amount = Money.round(Objects.requireNonNull(amount, "amount"));
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("Discount cannot be negative");
        }
    }

    @Override
    public BigDecimal calculateDiscount(BigDecimal itemsSubtotal) {
        return amount.min(Money.round(itemsSubtotal.max(BigDecimal.ZERO)));
    }
}

package com.kareem.fooddelivery.strategy.discount;

import java.math.BigDecimal;

/** Leaves the item subtotal unchanged. */
public class NoDiscountStrategy implements DiscountStrategy {
    @Override
    public BigDecimal calculateDiscount(BigDecimal itemsSubtotal) {
        return BigDecimal.ZERO;
    }
}

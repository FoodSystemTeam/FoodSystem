package com.kareem.fooddelivery.strategy.discount;

import java.math.BigDecimal;

/** Computes a nonnegative discount from the item subtotal. */
public interface DiscountStrategy {
    BigDecimal calculateDiscount(BigDecimal itemsSubtotal);
}

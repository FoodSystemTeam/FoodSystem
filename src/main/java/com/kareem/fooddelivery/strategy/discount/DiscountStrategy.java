package com.kareem.fooddelivery.strategy.discount;

import java.math.BigDecimal;

/** Computes a nonnegative discount from the item subtotal. */
public interface DiscountStrategy {
    /**
     * Calculates a discount for an item subtotal.
     *
     * @param itemsSubtotal subtotal to discount
     * @return discount amount
     */
    BigDecimal calculateDiscount(BigDecimal itemsSubtotal);
}

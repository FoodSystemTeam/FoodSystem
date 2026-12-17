package com.kareem.fooddelivery.model;

import java.math.BigDecimal;
import java.util.Objects;

/** Immutable price breakdown: items + delivery fee - discount = final total. */
public class Bill {
    private final BigDecimal itemsTotal;
    private final BigDecimal deliveryFee;
    private final BigDecimal discount;
    private final BigDecimal finalTotal;
    private final String pricingStrategy;

    public Bill(BigDecimal itemsTotal, BigDecimal deliveryFee, BigDecimal discount,
                BigDecimal finalTotal, String pricingStrategy) {
        Objects.requireNonNull(finalTotal, "finalTotal");
        if (finalTotal.signum() < 0) {
            throw new IllegalArgumentException("Final total cannot be negative");
        }
        this.itemsTotal = itemsTotal;
        this.deliveryFee = deliveryFee;
        this.discount = discount;
        this.finalTotal = finalTotal;
        this.pricingStrategy = pricingStrategy;
    }

    public BigDecimal getItemsTotal() { return itemsTotal; }
    public BigDecimal getDeliveryFee() { return deliveryFee; }
    public BigDecimal getDiscount() { return discount; }
    public BigDecimal getFinalTotal() { return finalTotal; }
    public String getPricingStrategy() { return pricingStrategy; }
}

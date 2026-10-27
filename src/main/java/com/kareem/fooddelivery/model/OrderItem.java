package com.kareem.fooddelivery.model;

import java.math.BigDecimal;

/** Snapshot of a menu item at order time (price changes won't affect old orders). */
public class OrderItem {
    private final Long menuItemId;
    private final String name;
    private final BigDecimal unitPrice;
    private final int quantity;

    public OrderItem(Long menuItemId, String name, BigDecimal unitPrice, int quantity) {
        this.menuItemId = menuItemId;
        this.name = name;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    public BigDecimal getSubtotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public Long getMenuItemId() { return menuItemId; }
    public String getName() { return name; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public int getQuantity() { return quantity; }
}

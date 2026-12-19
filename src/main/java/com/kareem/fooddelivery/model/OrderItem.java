package com.kareem.fooddelivery.model;

import java.math.BigDecimal;

/** Snapshot of a menu item at order time (price changes won't affect old orders). */
public class OrderItem {
    private final Long menuItemId;
    private final String name;
    private final BigDecimal unitPrice;
    private final int quantity;

    /**
     * Creates an order-line snapshot.
     *
     * @param menuItemId identifier of the source menu item
     * @param name item name captured at order time
     * @param unitPrice unit price captured at order time
     * @param quantity number of units ordered
     */
    public OrderItem(Long menuItemId, String name, BigDecimal unitPrice, int quantity) {
        this.menuItemId = menuItemId;
        this.name = name;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    /** Calculates the line subtotal.
     * @return unit price multiplied by quantity
     */
    public BigDecimal getSubtotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    /** Returns the identifier of the source menu item.
     * @return source menu-item identifier
     */
    public Long getMenuItemId() { return menuItemId; }
    /** Returns the item name captured at order time.
     * @return snapshot item name
     */
    public String getName() { return name; }
    /** Returns the unit price captured at order time.
     * @return snapshot unit price
     */
    public BigDecimal getUnitPrice() { return unitPrice; }
    /** Returns the number of units ordered.
     * @return item quantity
     */
    public int getQuantity() { return quantity; }
}

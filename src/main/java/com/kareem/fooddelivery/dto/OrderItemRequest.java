package com.kareem.fooddelivery.dto;

/** What the caller (UI/API) sends: which item, how many. */
public class OrderItemRequest {
    private final Long menuItemId;
    private final int quantity;

    public OrderItemRequest(Long menuItemId, int quantity) {
        this.menuItemId = menuItemId;
        this.quantity = quantity;
    }

    public Long getMenuItemId() { return menuItemId; }
    public int getQuantity() { return quantity; }
}

package com.kareem.fooddelivery.dto;

/** What the caller (UI/API) sends: which item, how many. */
public class OrderItemRequest {
    private final Long menuItemId;
    private final int quantity;

    /**
     * Creates an order-item request.
     *
     * @param menuItemId identifier of the menu item
     * @param quantity requested quantity
     */
    public OrderItemRequest(Long menuItemId, int quantity) {
        this.menuItemId = menuItemId;
        this.quantity = quantity;
    }

    /** Returns the identifier of the requested menu item.
     * @return menu-item identifier
     */
    public Long getMenuItemId() { return menuItemId; }
    /** Returns the requested quantity.
     * @return requested quantity
     */
    public int getQuantity() { return quantity; }
}

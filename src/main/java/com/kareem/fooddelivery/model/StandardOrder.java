package com.kareem.fooddelivery.model;

import java.util.List;

/** Normal delivery policies, no extra fee. */
public class StandardOrder extends Order {
    /**
     * Creates a standard order.
     *
     * @param customerId identifier of the customer
     * @param restaurantId identifier of the restaurant
     * @param items item snapshots for the order
     * @param deliveryAddress delivery destination
     */
    public StandardOrder(Long customerId, Long restaurantId, List<OrderItem> items, Address deliveryAddress) {
        super(customerId, restaurantId, items, deliveryAddress);
    }
}

package com.kareem.fooddelivery.model;

import java.util.List;

/** Normal delivery policies, no extra fee. */
public class StandardOrder extends Order {
    public StandardOrder(Long customerId, Long restaurantId, List<OrderItem> items, Address deliveryAddress) {
        super(customerId, restaurantId, items, deliveryAddress);
    }
}

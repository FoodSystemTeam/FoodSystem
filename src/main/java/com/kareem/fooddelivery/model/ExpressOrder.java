package com.kareem.fooddelivery.model;

import java.math.BigDecimal;
import java.util.List;

/** Express orders always pay an additional delivery fee. */
public class ExpressOrder extends Order {
    public static final BigDecimal EXPRESS_FEE = new BigDecimal("5.00");

    public ExpressOrder(Long customerId, Long restaurantId, List<OrderItem> items, Address deliveryAddress) {
        super(customerId, restaurantId, items, deliveryAddress);
    }

    @Override
    public BigDecimal getAdditionalDeliveryFee() {
        return EXPRESS_FEE;
    }

    @Override
    public OrderType getType() {
        return OrderType.EXPRESS;
    }
}

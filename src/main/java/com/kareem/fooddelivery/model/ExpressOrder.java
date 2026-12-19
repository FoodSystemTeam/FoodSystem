package com.kareem.fooddelivery.model;

import java.math.BigDecimal;
import java.util.List;

/** Express orders always pay an additional delivery fee. */
public class ExpressOrder extends Order {
    /** Fixed additional delivery fee charged for an express order. */
    public static final BigDecimal EXPRESS_FEE = new BigDecimal("5.00");

    /**
     * Creates an express order.
     *
     * @param customerId identifier of the customer
     * @param restaurantId identifier of the restaurant
     * @param items item snapshots for the order
     * @param deliveryAddress delivery destination
     */
    public ExpressOrder(Long customerId, Long restaurantId, List<OrderItem> items, Address deliveryAddress) {
        super(customerId, restaurantId, items, deliveryAddress);
    }

    /** Returns the fixed additional express delivery fee.
     * @return express delivery fee
     */
    @Override
    public BigDecimal getAdditionalDeliveryFee() {
        return EXPRESS_FEE;
    }

    /** Identifies this order as express.
     * @return {@link OrderType#EXPRESS}
     */
    @Override
    public OrderType getType() {
        return OrderType.EXPRESS;
    }
}

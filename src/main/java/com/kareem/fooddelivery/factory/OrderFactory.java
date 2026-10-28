package com.kareem.fooddelivery.factory;

import com.kareem.fooddelivery.exception.InvalidOrderException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.ExpressOrder;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderItem;
import com.kareem.fooddelivery.model.OrderType;
import com.kareem.fooddelivery.model.ScheduledOrder;
import com.kareem.fooddelivery.model.StandardOrder;
import java.time.LocalDateTime;
import java.util.List;

/** Factory pattern: builds the right Order subclass for an OrderType. */
public class OrderFactory {
    public Order create(OrderType type, Long customerId, Long restaurantId, List<OrderItem> items,
                        Address address, LocalDateTime scheduledFor) {
        if (type == null) {
            throw new InvalidOrderException("Order type is required");
        }
        switch (type) {
            case EXPRESS:   return new ExpressOrder(customerId, restaurantId, items, address);
            case SCHEDULED: return new ScheduledOrder(customerId, restaurantId, items, address, scheduledFor);
            default:        return new StandardOrder(customerId, restaurantId, items, address);
        }
    }
}

package com.kareem.fooddelivery.model;

import com.kareem.fooddelivery.exception.InvalidOrderException;
import java.time.LocalDateTime;
import java.util.List;
import com.kareem.fooddelivery.util.SystemTimeProvider;

/** Scheduled orders must be delivered at a future time. */
public class ScheduledOrder extends Order {
    private final LocalDateTime scheduledFor;

    public ScheduledOrder(Long customerId, Long restaurantId, List<OrderItem> items,
                          Address deliveryAddress, LocalDateTime scheduledFor) {
        super(customerId, restaurantId, items, deliveryAddress);
        this.scheduledFor = scheduledFor;
    }

    public LocalDateTime getScheduledFor() { return scheduledFor; }

    @Override
    public OrderType getType() {
        return OrderType.SCHEDULED;
    }

    @Override
    public void validateTypeRules() {
        validateTypeRules(new SystemTimeProvider().now());
    }

    public void validateTypeRules(LocalDateTime now) {
        if (now == null) {
            throw new IllegalArgumentException("Current time is required");
        }
        if (scheduledFor == null || !scheduledFor.isAfter(now)) {
            throw new InvalidOrderException("Scheduled orders require a future delivery time");
        }
    }
}

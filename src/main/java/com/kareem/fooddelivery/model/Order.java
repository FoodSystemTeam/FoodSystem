package com.kareem.fooddelivery.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Order implements Identifiable {
    private Long id;
    private final Long customerId;
    private final Long restaurantId;
    private final List<OrderItem> items;
    private final Address deliveryAddress;
    private OrderStatus status;
    private final LocalDateTime createdAt;
    private Long driverId;

    public Order(Long customerId, Long restaurantId, List<OrderItem> items, Address deliveryAddress) {
        this.customerId = customerId;
        this.restaurantId = restaurantId;
        this.items = Collections.unmodifiableList(new ArrayList<>(items));
        this.deliveryAddress = deliveryAddress;
        this.status = OrderStatus.PENDING;
        this.createdAt = LocalDateTime.now();
    }

    /** Items total only. Delivery fee/pricing arrives in Sprint 4. */
    public BigDecimal getTotal() {
        return items.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public int getTotalQuantity() {
        return items.stream().mapToInt(OrderItem::getQuantity).sum();
    }

    @Override public Long getId() { return id; }
    @Override public void setId(Long id) { this.id = id; }
    public Long getCustomerId() { return customerId; }
    public Long getRestaurantId() { return restaurantId; }
    public List<OrderItem> getItems() { return items; }
    public Address getDeliveryAddress() { return deliveryAddress; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public Long getDriverId() { return driverId; }
    public void setDriverId(Long driverId) { this.driverId = driverId; }
}

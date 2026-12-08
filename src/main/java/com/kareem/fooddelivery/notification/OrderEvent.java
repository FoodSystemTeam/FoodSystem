package com.kareem.fooddelivery.notification;

import com.kareem.fooddelivery.model.Driver;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.Restaurant;
import java.util.Objects;

/** Immutable description of an order event. Referenced domain entities remain mutable. */
public final class OrderEvent {
    private final Order order;
    private final OrderEventType type;
    private final OrderStatus previousStatus;
    private final OrderStatus newStatus;
    private final Driver driver;
    private final Restaurant restaurant;

    public OrderEvent(Order order, OrderEventType type, OrderStatus previousStatus,
                      OrderStatus newStatus, Driver driver, Restaurant restaurant) {
        this.order = Objects.requireNonNull(order, "order");
        this.type = Objects.requireNonNull(type, "type");
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.driver = driver;
        this.restaurant = restaurant;
    }

    public Order getOrder() { return order; }
    public OrderEventType getType() { return type; }
    public OrderStatus getPreviousStatus() { return previousStatus; }
    public OrderStatus getNewStatus() { return newStatus; }
    public Driver getDriver() { return driver; }
    public Restaurant getRestaurant() { return restaurant; }
}

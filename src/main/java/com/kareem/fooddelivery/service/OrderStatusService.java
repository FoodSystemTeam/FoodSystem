package com.kareem.fooddelivery.service;

import com.kareem.fooddelivery.exception.IllegalOrderStateException;
import com.kareem.fooddelivery.exception.NotFoundException;
import com.kareem.fooddelivery.model.DriverStatus;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.notification.NotificationService;
import com.kareem.fooddelivery.repository.DriverRepository;
import com.kareem.fooddelivery.repository.OrderRepository;

/** US4.1 - the only place an order's status changes: validates, saves, frees driver, notifies. */
public class OrderStatusService {
    private final OrderRepository orderRepository;
    private final DriverRepository driverRepository;
    private final NotificationService notificationService;

    public OrderStatusService(OrderRepository orderRepository, DriverRepository driverRepository,
                              NotificationService notificationService) {
        this.orderRepository = orderRepository;
        this.driverRepository = driverRepository;
        this.notificationService = notificationService;
    }

    public Order updateStatus(Long orderId, OrderStatus newStatus) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order not found: " + orderId));
        return applyStatus(order, newStatus);
    }

    public Order applyStatus(Order order, OrderStatus newStatus) {
        OrderStatus current = order.getStatus();
        if (current.isFinal()) {
            throw new IllegalOrderStateException("Order is " + current + " and cannot be modified");
        }
        if (!current.canTransitionTo(newStatus)) {
            throw new IllegalOrderStateException("Invalid status transition: " + current + " -> " + newStatus);
        }
        order.setStatus(newStatus);
        if (newStatus.isFinal()) {
            releaseDriver(order);
        }
        orderRepository.save(order);
        notificationService.send(order.getCustomerId(), messageFor(order, newStatus));
        return order;
    }

    private void releaseDriver(Order order) {
        if (order.getDriverId() == null) {
            return;
        }
        driverRepository.findById(order.getDriverId()).ifPresent(driver -> {
            driver.setStatus(DriverStatus.AVAILABLE);
            driverRepository.save(driver);
        });
    }

    private String messageFor(Order order, OrderStatus status) {
        String ref = "Order #" + order.getId();
        switch (status) {
            case OUT_FOR_DELIVERY: return ref + " is out for delivery";
            case DELIVERED:        return ref + " has been delivered";
            default:               return ref + " status changed to " + status;
        }
    }
}

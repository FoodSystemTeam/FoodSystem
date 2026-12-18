package com.kareem.fooddelivery.service;

import com.kareem.fooddelivery.exception.DriverNotAssignedException;
import com.kareem.fooddelivery.exception.IllegalOrderStateException;
import com.kareem.fooddelivery.exception.NotFoundException;
import com.kareem.fooddelivery.model.Driver;
import com.kareem.fooddelivery.model.DriverStatus;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.notification.NotificationService;
import com.kareem.fooddelivery.notification.CustomerNotificationObserver;
import com.kareem.fooddelivery.notification.OrderEvent;
import com.kareem.fooddelivery.notification.OrderEventPublisher;
import com.kareem.fooddelivery.notification.OrderEventType;
import com.kareem.fooddelivery.repository.DriverRepository;
import com.kareem.fooddelivery.repository.OrderRepository;

/** US4.1 - the only place an order's status changes: validates, saves, frees driver, notifies. */
public class OrderStatusService {
    private final OrderRepository orderRepository;
    private final DriverRepository driverRepository;
    private final OrderEventPublisher eventPublisher;

    public OrderStatusService(OrderRepository orderRepository, DriverRepository driverRepository,
                              NotificationService notificationService) {
        this(orderRepository, driverRepository, customerPublisher(notificationService));
    }

    public OrderStatusService(OrderRepository orderRepository, DriverRepository driverRepository,
                              OrderEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.driverRepository = driverRepository;
        this.eventPublisher = java.util.Objects.requireNonNull(eventPublisher, "eventPublisher");
    }

    private static OrderEventPublisher customerPublisher(NotificationService notifications) {
        OrderEventPublisher publisher = new OrderEventPublisher();
        publisher.subscribe(new CustomerNotificationObserver(notifications));
        return publisher;
    }

    public Order updateStatus(Long orderId, OrderStatus newStatus) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException(ServiceMessages.ORDER_NOT_FOUND + orderId));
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
        Long driverId = order.getDriverId();
        if (newStatus == OrderStatus.OUT_FOR_DELIVERY && driverId == null) {
            throw new DriverNotAssignedException();
        }

        Driver driver = newStatus.isFinal() == true && driverId != null
                ? driverRepository.findById(driverId).orElse(null) : null;
        DriverStatus previousDriverStatus = driver == null ? null : driver.getStatus();
        try {
            order.setStatus(newStatus);
            if (driver != null) {
                driver.setStatus(DriverStatus.AVAILABLE);
                driverRepository.save(driver);
            }
            orderRepository.save(order);
        } catch (RuntimeException failure) {
            PersistenceRollback.restore(failure, () -> order.setStatus(current));
            if (driver != null) {
                PersistenceRollback.restore(failure, () -> driver.setStatus(previousDriverStatus));
            }
            throw failure;
        }
        eventPublisher.notifyObservers(new OrderEvent(order, OrderEventType.STATUS_CHANGED,
                current, newStatus, null, null));
        return order;
    }
}

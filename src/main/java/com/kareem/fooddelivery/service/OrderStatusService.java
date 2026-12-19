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

/**
 * Validates order-status transitions, persists the order and any driver release, and publishes
 * status-change events to the configured observers.
 */
public class OrderStatusService {
    /** Repository used to load and persist orders. */
    private final OrderRepository orderRepository;
    /** Repository used to look up and release assigned drivers. */
    private final DriverRepository driverRepository;
    /** Publisher that notifies observers after a successful status change. */
    private final OrderEventPublisher eventPublisher;

    /**
     * Creates a status service with customer notifications routed through an observer.
     *
     * @param orderRepository repository used to load and persist orders
     * @param driverRepository repository used to look up and release assigned drivers
     * @param notificationService service used by the customer notification observer
     * @throws NullPointerException if {@code notificationService} is {@code null}
     */
    public OrderStatusService(OrderRepository orderRepository, DriverRepository driverRepository,
                              NotificationService notificationService) {
        this(orderRepository, driverRepository, customerPublisher(notificationService));
    }

    /**
     * Creates a status service that publishes events to the supplied observers.
     *
     * @param orderRepository repository used to load and persist orders
     * @param driverRepository repository used to look up and release assigned drivers
     * @param eventPublisher publisher notified after a successful status change
     * @throws NullPointerException if {@code eventPublisher} is {@code null}
     */
    public OrderStatusService(OrderRepository orderRepository, DriverRepository driverRepository,
                              OrderEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.driverRepository = driverRepository;
        this.eventPublisher = java.util.Objects.requireNonNull(eventPublisher, "eventPublisher");
    }

    /**
     * Creates a publisher with a customer-notification observer.
     *
     * @param notifications service used to send customer notifications
     * @return publisher configured with the customer-notification observer
     * @throws NullPointerException if {@code notifications} is {@code null}
     */
    private static OrderEventPublisher customerPublisher(NotificationService notifications) {
        OrderEventPublisher publisher = new OrderEventPublisher();
        publisher.subscribe(new CustomerNotificationObserver(notifications));
        return publisher;
    }

    /**
     * Loads an order and applies the requested status transition.
     *
     * @param orderId identifier of the order to update
     * @param newStatus status to apply
     * @return the updated and persisted order
     * @throws NotFoundException if no order has the supplied identifier
     * @throws IllegalOrderStateException if the order is final or the transition is not permitted
     * @throws DriverNotAssignedException if the transition is to {@link OrderStatus#OUT_FOR_DELIVERY}
     *                                     and no driver is assigned
     */
    public Order updateStatus(Long orderId, OrderStatus newStatus) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException(ServiceMessages.ORDER_NOT_FOUND + orderId));
        return applyStatus(order, newStatus);
    }

    /**
     * Applies a permitted status transition, persists the order and any released driver, then
     * notifies the event publisher.
     *
     * @param order order whose status will change
     * @param newStatus status to apply
     * @return the updated and persisted order
     * @throws IllegalOrderStateException if the order is final or the transition is not permitted
     * @throws DriverNotAssignedException if the transition is to {@link OrderStatus#OUT_FOR_DELIVERY}
     *                                     and no driver is assigned
     */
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

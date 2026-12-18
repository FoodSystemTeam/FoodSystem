package com.kareem.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.kareem.fooddelivery.exception.IllegalOrderStateException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Driver;
import com.kareem.fooddelivery.model.DriverStatus;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderItem;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.notification.OrderEvent;
import com.kareem.fooddelivery.notification.OrderEventPublisher;
import com.kareem.fooddelivery.notification.OrderEventType;
import com.kareem.fooddelivery.repository.InMemoryDriverRepository;
import com.kareem.fooddelivery.repository.InMemoryOrderRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderStatusDriverRequirementTest {
    private final InMemoryOrderRepository orders = spy(new InMemoryOrderRepository());
    private final InMemoryDriverRepository drivers = new InMemoryDriverRepository();
    private final OrderEventPublisher publisher = new OrderEventPublisher();
    private final List<OrderEvent> events = new ArrayList<>();
    private final OrderStatusService service = new OrderStatusService(orders, drivers, publisher);

    private Order seed(OrderStatus status, Long driverId) {
        Order order = new Order(7L, 3L, List.of(new OrderItem(1L, "Soup", BigDecimal.TEN, 1)),
                new Address("Main Street", "Nablus", 32.223, 35.256));
        order.setStatus(status);
        order.setDriverId(driverId);
        orders.save(order);
        clearInvocations(orders);
        publisher.subscribe(events::add);
        return order;
    }

    @Test
    void dispatchWithoutDriverIsRejected() {
        Order order = seed(OrderStatus.READY, null);
        assertThrows(IllegalOrderStateException.class,
                () -> service.updateStatus(order.getId(), OrderStatus.OUT_FOR_DELIVERY));
    }

    // Inspect effects even when the service incorrectly returns normally.
    private void attemptDispatch(Order order) {
        try {
            service.updateStatus(order.getId(), OrderStatus.OUT_FOR_DELIVERY);
        } catch (IllegalOrderStateException expected) {
            // The exception contract is asserted separately.
        }
    }

    @Test
    void unassignedOrderRemainsReady() {
        Order order = seed(OrderStatus.READY, null);
        attemptDispatch(order);
        Order stored = orders.findById(order.getId()).orElseThrow();
        assertAll(
                () -> assertEquals(OrderStatus.READY, order.getStatus(), "Original order"),
                () -> assertEquals(OrderStatus.READY, stored.getStatus(), "Stored order"),
                () -> assertNull(stored.getDriverId()));
    }

    @Test
    void unassignedDispatchDoesNotSaveOrPublishStatusChange() {
        Order order = seed(OrderStatus.READY, null);
        attemptDispatch(order);
        assertAll(
                () -> verify(orders, never()).save(any(Order.class)),
                () -> assertEquals(0, events.stream()
                        .filter(event -> event.getType() == OrderEventType.STATUS_CHANGED).count(),
                        "Status changes received by subscriber"));
    }

    @Test
    void assignedOrderCanDispatchAndKeepsItsDriverBusy() {
        Driver driver = new Driver("Sam", 32.22, 35.25, 30);
        driver.setStatus(DriverStatus.BUSY);
        drivers.save(driver);
        Order order = seed(OrderStatus.READY, driver.getId());
        assertTransition(order, OrderStatus.OUT_FOR_DELIVERY);
        assertEquals(driver.getId(), orders.findById(order.getId()).orElseThrow().getDriverId());
        assertEquals(DriverStatus.BUSY, drivers.findById(driver.getId()).orElseThrow().getStatus());
    }

    @Test
    void preparationCanFinishBeforeDriverAssignment() {
        Order order = seed(OrderStatus.PREPARING, null);
        assertTransition(order, OrderStatus.READY);
        assertNull(orders.findById(order.getId()).orElseThrow().getDriverId());
    }

    private void assertTransition(Order order, OrderStatus target) {
        OrderStatus previous = order.getStatus();
        Order updated = service.updateStatus(order.getId(), target);
        assertEquals(target, updated.getStatus());
        assertEquals(target, orders.findById(order.getId()).orElseThrow().getStatus());
        verify(orders).save(any(Order.class));
        assertEquals(1, events.size());
        OrderEvent event = events.get(0);
        assertEquals(OrderEventType.STATUS_CHANGED, event.getType());
        assertEquals(order.getId(), event.getOrder().getId());
        assertEquals(previous, event.getPreviousStatus());
        assertEquals(target, event.getNewStatus());
    }
}

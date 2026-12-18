package com.kareem.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.spy;

import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Driver;
import com.kareem.fooddelivery.model.DriverStatus;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderItem;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.notification.NotificationService;
import com.kareem.fooddelivery.repository.InMemoryDriverRepository;
import com.kareem.fooddelivery.repository.InMemoryOrderRepository;
import com.kareem.fooddelivery.repository.InMemoryRestaurantRepository;
import java.math.BigDecimal;
import java.util.Collections;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class OrderDriverConsistencyTest {
    enum FailedSave { DRIVER, ORDER }

    private final InMemoryOrderRepository orders = spy(new InMemoryOrderRepository());
    private final InMemoryDriverRepository drivers = spy(new InMemoryDriverRepository());
    private final InMemoryRestaurantRepository restaurants = new InMemoryRestaurantRepository();
    private final NotificationService notifications = (userId, message) -> { };
    private final Driver driver = drivers.save(new Driver("Sam", 0, 0, 30));
    private final IllegalStateException failure = new IllegalStateException("Save failed");

    @ParameterizedTest
    @EnumSource(FailedSave.class)
    void failedAssignmentKeepsDriverAvailableAndOrderUnassigned(FailedSave failedSave) {
        Order order = saveOrder(OrderStatus.PENDING, null);
        DeliveryAssignmentService service = new DeliveryAssignmentService(
                orders, restaurants, drivers, notifications);
        failNextSave(failedSave);

        assertSame(failure, assertThrows(IllegalStateException.class,
                () -> service.assignDriver(order.getId(), driver.getId())));
        assertStoredState(order.getId(), OrderStatus.PENDING, null, DriverStatus.AVAILABLE);
    }

    @ParameterizedTest
    @EnumSource(FailedSave.class)
    void failedDeliveryKeepsDriverBusyAndOrderInTransit(FailedSave failedSave) {
        driver.setStatus(DriverStatus.BUSY);
        drivers.save(driver);
        Order order = saveOrder(OrderStatus.OUT_FOR_DELIVERY, driver.getId());
        OrderStatusService service = new OrderStatusService(orders, drivers, notifications);
        failNextSave(failedSave);

        assertSame(failure, assertThrows(IllegalStateException.class,
                () -> service.updateStatus(order.getId(), OrderStatus.DELIVERED)));
        assertStoredState(order.getId(), OrderStatus.OUT_FOR_DELIVERY, driver.getId(), DriverStatus.BUSY);
    }

    private Order saveOrder(OrderStatus status, Long driverId) {
        Restaurant restaurant = restaurants.save(
                new Restaurant("Cafe", true, 0, 0, 5, BigDecimal.ZERO));
        Order order = new Order(7L, restaurant.getId(),
                Collections.singletonList(new OrderItem(1L, "Soup", BigDecimal.TEN, 1)),
                new Address("Delivery St", "City", 0, 0.01));
        order.setStatus(status);
        order.setDriverId(driverId);
        return orders.save(order);
    }

    private void failNextSave(FailedSave failedSave) {
        if (failedSave == FailedSave.DRIVER) {
            doThrow(failure).doCallRealMethod().when(drivers).save(any(Driver.class));
        } else {
            doThrow(failure).doCallRealMethod().when(orders).save(any(Order.class));
        }
    }

    private void assertStoredState(Long orderId, OrderStatus status, Long driverId, DriverStatus availability) {
        Order storedOrder = orders.findById(orderId).orElseThrow();
        Driver storedDriver = drivers.findById(driver.getId()).orElseThrow();
        assertAll(
                () -> assertEquals(status, storedOrder.getStatus(), "Order status"),
                () -> assertEquals(driverId, storedOrder.getDriverId(), "Assigned driver"),
                () -> assertEquals(availability, storedDriver.getStatus(), "Driver status"));
    }
}

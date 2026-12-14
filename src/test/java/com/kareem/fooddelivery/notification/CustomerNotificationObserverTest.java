package com.kareem.fooddelivery.notification;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Driver;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderItem;
import com.kareem.fooddelivery.model.OrderStatus;
import java.math.BigDecimal;
import java.util.Collections;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class CustomerNotificationObserverTest {
    private static final Long CUSTOMER_ID = 10L;
    private static final Long ORDER_ID = 30L;

    private NotificationService notifications;
    private CustomerNotificationObserver observer;
    private Order order;

    @BeforeEach
    void setUp() {
        notifications = mock(NotificationService.class);
        observer = new CustomerNotificationObserver(notifications);
        order = new Order(
                CUSTOMER_ID,
                20L,
                Collections.singletonList(
                        new OrderItem(1L, "Meal", new BigDecimal("12.50"), 1)),
                new Address("Main St", "Test City", 32.0, 35.0));
        order.setId(ORDER_ID);
    }

    @Test
    void driverAssignmentSendsExpectedCustomerNotification() {
        Driver driver = new Driver("Layla", 32.0, 35.0, 40.0);

        observer.onOrderEvent(event(
                OrderEventType.DRIVER_ASSIGNED,
                null,
                null,
                driver,
                null));

        verify(notifications).send(
                CUSTOMER_ID,
                "Driver Layla has been assigned to order #30");
    }

    @Test
    void outForDeliverySendsExpectedCustomerNotification() {
        observer.onOrderEvent(event(
                OrderEventType.STATUS_CHANGED,
                OrderStatus.READY,
                OrderStatus.OUT_FOR_DELIVERY,
                null,
                null));

        verify(notifications).send(CUSTOMER_ID, "Order #30 is out for delivery");
    }

    @Test
    void deliveredSendsExpectedCustomerNotification() {
        observer.onOrderEvent(event(
                OrderEventType.STATUS_CHANGED,
                OrderStatus.OUT_FOR_DELIVERY,
                OrderStatus.DELIVERED,
                null,
                null));

        verify(notifications).send(CUSTOMER_ID, "Order #30 has been delivered");
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {
            "PENDING",
            "CONFIRMED",
            "PREPARING",
            "READY",
            "CANCELLED"
    })
    void statusChangedForNonSpecialStatusSendsGenericCustomerNotification(OrderStatus status) {
        observer.onOrderEvent(event(
                OrderEventType.STATUS_CHANGED,
                null,
                status,
                null,
                null));

        verify(notifications).send(
                CUSTOMER_ID,
                "Order #30 status changed to " + status);
    }

    @Test
    void orderPlacedProducesNoCustomerNotification() {
        observer.onOrderEvent(event(
                OrderEventType.ORDER_PLACED,
                null,
                OrderStatus.PENDING,
                null,
                null));

        verify(notifications, never()).send(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    void driverAssignmentWithMissingDriverProducesNoNotification() {
        observer.onOrderEvent(event(
                OrderEventType.DRIVER_ASSIGNED,
                null,
                null,
                null,
                null));

        verify(notifications, never()).send(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    void constructorRejectsNullNotificationService() {
        assertThrows(NullPointerException.class,
                () -> new CustomerNotificationObserver(null));
    }

    private OrderEvent event(OrderEventType type,
                             OrderStatus previousStatus,
                             OrderStatus newStatus,
                             Driver driver,
                             com.kareem.fooddelivery.model.Restaurant restaurant) {
        return new OrderEvent(order, type, previousStatus, newStatus, driver, restaurant);
    }
}

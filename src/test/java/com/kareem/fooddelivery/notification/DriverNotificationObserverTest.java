package com.kareem.fooddelivery.notification;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Driver;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderItem;
import com.kareem.fooddelivery.model.OrderStatus;
import java.math.BigDecimal;
import java.util.Collections;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DriverNotificationObserverTest {
    private static final Long CUSTOMER_ID = 10L;
    private static final Long ORDER_ID = 30L;
    private static final Long RESTAURANT_ID = 20L;
    private static final Long DRIVER_ID = 50L;

    private NotificationService notifications;
    private DriverNotificationObserver observer;
    private Order order;

    @BeforeEach
    void setUp() {
        notifications = mock(NotificationService.class);
        observer = new DriverNotificationObserver(notifications);
        order = new Order(
                CUSTOMER_ID,
                RESTAURANT_ID,
                Collections.singletonList(
                        new OrderItem(1L, "Meal", new BigDecimal("12.50"), 1)),
                new Address("Main St", "Test City", 32.0, 35.0));
        order.setId(ORDER_ID);
    }

    @Test
    void driverAssignedSendsExpectedDriverNotification() {
        Driver eventDriver = driver(DRIVER_ID);

        observer.onOrderEvent(event(
                OrderEventType.DRIVER_ASSIGNED,
                null,
                null,
                eventDriver));

        verify(notifications).send(DRIVER_ID, "You have been assigned to Order #30");
    }

    @Test
    void readyStatusSendsExpectedPickupNotification() {
        order.setDriverId(DRIVER_ID);

        observer.onOrderEvent(event(
                OrderEventType.STATUS_CHANGED,
                OrderStatus.PREPARING,
                OrderStatus.READY,
                null));

        verify(notifications).send(DRIVER_ID, "Order #30 is ready for pickup");
    }

    @Test
    void cancelledStatusSendsExpectedCancellationNotification() {
        order.setDriverId(DRIVER_ID);

        observer.onOrderEvent(event(
                OrderEventType.STATUS_CHANGED,
                OrderStatus.CONFIRMED,
                OrderStatus.CANCELLED,
                null));

        verify(notifications).send(DRIVER_ID, "Order #30 has been cancelled");
    }

    @Test
    void eventProvidedDriverTakesPrecedenceOverOrderDriverId() {
        order.setDriverId(99L);
        Driver eventDriver = driver(DRIVER_ID);

        observer.onOrderEvent(event(
                OrderEventType.DRIVER_ASSIGNED,
                null,
                null,
                eventDriver));

        verify(notifications).send(DRIVER_ID, "You have been assigned to Order #30");
        verify(notifications, never()).send(
                org.mockito.ArgumentMatchers.eq(99L),
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    void statusChangeUsesOrderDriverIdWhenEventDriverIsMissing() {
        order.setDriverId(DRIVER_ID);

        observer.onOrderEvent(event(
                OrderEventType.STATUS_CHANGED,
                OrderStatus.PREPARING,
                OrderStatus.READY,
                null));

        verify(notifications).send(DRIVER_ID, "Order #30 is ready for pickup");
    }

    @Test
    void otherStatusChangesProduceNoDriverNotification() {
        order.setDriverId(DRIVER_ID);

        observer.onOrderEvent(event(
                OrderEventType.STATUS_CHANGED,
                OrderStatus.PENDING,
                OrderStatus.CONFIRMED,
                null));

        verifyNoInteractions(notifications);
    }

    @Test
    void orderPlacedProducesNoDriverNotification() {
        order.setDriverId(DRIVER_ID);

        observer.onOrderEvent(event(
                OrderEventType.ORDER_PLACED,
                null,
                OrderStatus.PENDING,
                null));

        verifyNoInteractions(notifications);
    }

    @Test
    void missingEventDriverAndOrderDriverIdProduceNoNotification() {
        observer.onOrderEvent(event(
                OrderEventType.DRIVER_ASSIGNED,
                null,
                null,
                null));

        verifyNoInteractions(notifications);
    }

    @Test
    void eventDriverWithoutIdDoesNotFallBackToOrderDriverId() {
        order.setDriverId(DRIVER_ID);
        Driver eventDriver = driver(null);

        observer.onOrderEvent(event(
                OrderEventType.DRIVER_ASSIGNED,
                null,
                null,
                eventDriver));

        verifyNoInteractions(notifications);
    }

    @Test
    void nullStatusOnStatusChangeProducesNoNotification() {
        order.setDriverId(DRIVER_ID);

        observer.onOrderEvent(event(
                OrderEventType.STATUS_CHANGED,
                OrderStatus.PENDING,
                null,
                null));

        verifyNoInteractions(notifications);
    }

    @Test
    void constructorRejectsNullNotificationService() {
        assertThrows(NullPointerException.class,
                () -> new DriverNotificationObserver(null));
    }

    private static Driver driver(Long id) {
        Driver driver = new Driver("Layla", 32.0, 35.0, 40.0);
        driver.setId(id);
        return driver;
    }

    private OrderEvent event(OrderEventType type,
                             OrderStatus previousStatus,
                             OrderStatus newStatus,
                             Driver driver) {
        return new OrderEvent(order, type, previousStatus, newStatus, driver, null);
    }
}

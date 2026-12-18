package com.kareem.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kareem.fooddelivery.exception.IllegalOrderStateException;
import com.kareem.fooddelivery.exception.NotFoundException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Driver;
import com.kareem.fooddelivery.model.DriverStatus;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderItem;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.notification.NotificationService;
import com.kareem.fooddelivery.repository.DriverRepository;
import com.kareem.fooddelivery.repository.OrderRepository;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderStatusServiceTest {
    private static final Long ORDER_ID = 17L;
    private static final Long CUSTOMER_ID = 8L;
    private static final Long DRIVER_ID = 29L;

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private DriverRepository driverRepository;
    @Mock
    private NotificationService notificationService;

    private OrderStatusService service;

    @BeforeEach
    void setUp() {
        service = new OrderStatusService(orderRepository, driverRepository, notificationService);
    }

    @Test
    void updateStatusUpdatesExistingOrderReturnsItPersistsItAndNotifiesCustomer() {
        Order order = order(OrderStatus.PENDING, null);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        Order result = service.updateStatus(ORDER_ID, OrderStatus.CONFIRMED);

        assertSame(order, result);
        assertEquals(OrderStatus.CONFIRMED, result.getStatus());
        ArgumentCaptor<Order> savedOrder = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(savedOrder.capture());
        assertSame(order, savedOrder.getValue());
        verify(notificationService).send(CUSTOMER_ID, "Order #17 status changed to CONFIRMED");
        verify(driverRepository, never()).findById(any());
    }

    @Test
    void updateStatusRejectsUnknownOrderId() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.empty());

        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> service.updateStatus(ORDER_ID, OrderStatus.CONFIRMED));

        assertEquals("Order not found: 17", exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
        verify(notificationService, never()).send(any(), any());
    }

    @Test
    void outForDeliveryUsesSpecificNotificationMessage() {
        Order order = order(OrderStatus.READY, DRIVER_ID);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        Order result = service.updateStatus(ORDER_ID, OrderStatus.OUT_FOR_DELIVERY);

        assertSame(order, result);
        verify(orderRepository).save(order);
        verify(notificationService).send(CUSTOMER_ID, "Order #17 is out for delivery");
    }

    @Test
    void deliveredUsesSpecificNotificationMessageAndReleasesAssignedDriver() {
        Order order = order(OrderStatus.OUT_FOR_DELIVERY, DRIVER_ID);
        Driver driver = driver(DriverStatus.BUSY);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(driver));

        Order result = service.updateStatus(ORDER_ID, OrderStatus.DELIVERED);

        assertSame(order, result);
        assertEquals(OrderStatus.DELIVERED, result.getStatus());
        assertEquals(DriverStatus.AVAILABLE, driver.getStatus());
        verify(driverRepository).save(driver);
        verify(orderRepository).save(order);
        verify(notificationService).send(CUSTOMER_ID, "Order #17 has been delivered");
    }

    @Test
    void cancellingOrderReleasesAssignedDriverAndNotifiesCustomer() {
        Order order = order(OrderStatus.PENDING, DRIVER_ID);
        Driver driver = driver(DriverStatus.BUSY);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(driver));

        Order result = service.updateStatus(ORDER_ID, OrderStatus.CANCELLED);

        assertSame(order, result);
        assertEquals(OrderStatus.CANCELLED, result.getStatus());
        assertEquals(DriverStatus.AVAILABLE, driver.getStatus());
        verify(driverRepository).save(driver);
        verify(orderRepository).save(order);
        verify(notificationService).send(CUSTOMER_ID, "Order #17 status changed to CANCELLED");
    }

    @ParameterizedTest
    @CsvSource({
        "PENDING, CONFIRMED",
        "CONFIRMED, PREPARING",
        "PREPARING, READY",
        "READY, OUT_FOR_DELIVERY"
    })
    void nonfinalStatusChangesDoNotReleaseAssignedDriver(OrderStatus current, OrderStatus next) {
        Order order = order(current, DRIVER_ID);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        Order result = service.updateStatus(ORDER_ID, next);

        assertSame(order, result);
        assertEquals(next, result.getStatus());
        verify(orderRepository).save(order);
        verify(driverRepository, never()).findById(any());
        verify(driverRepository, never()).save(any(Driver.class));
        String message = next == OrderStatus.OUT_FOR_DELIVERY
                ? "Order #17 is out for delivery"
                : "Order #17 status changed to " + next;
        verify(notificationService).send(CUSTOMER_ID, message);
    }

    @Test
    void finalStatusWithoutAssignedDriverDoesNotLookUpDriver() {
        Order order = order(OrderStatus.OUT_FOR_DELIVERY, null);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        service.updateStatus(ORDER_ID, OrderStatus.DELIVERED);

        verify(driverRepository, never()).findById(any());
        verify(driverRepository, never()).save(any(Driver.class));
        verify(orderRepository).save(order);
        verify(notificationService).send(CUSTOMER_ID, "Order #17 has been delivered");
    }

    @Test
    void finalStatusWithMissingDriverRecordStillPersistsAndNotifies() {
        Order order = order(OrderStatus.OUT_FOR_DELIVERY, DRIVER_ID);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.empty());

        Order result = service.updateStatus(ORDER_ID, OrderStatus.DELIVERED);

        assertSame(order, result);
        assertEquals(OrderStatus.DELIVERED, result.getStatus());
        verify(driverRepository).findById(DRIVER_ID);
        verify(driverRepository, never()).save(any(Driver.class));
        verify(orderRepository).save(order);
        verify(notificationService).send(CUSTOMER_ID, "Order #17 has been delivered");
    }

    @Test
    void applyStatusCanUpdateAnOrderWithoutRepositoryLookup() {
        Order order = order(OrderStatus.PENDING, null);

        Order result = service.applyStatus(order, OrderStatus.CONFIRMED);

        assertSame(order, result);
        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
        verify(orderRepository, never()).findById(any());
        verify(orderRepository).save(order);
        verify(notificationService).send(CUSTOMER_ID, "Order #17 status changed to CONFIRMED");
    }

    @Test
    void rejectsInvalidTransitionUnderCurrentTransitionRules() {
        Order order = order(OrderStatus.PENDING, null);

        IllegalOrderStateException exception = assertThrows(IllegalOrderStateException.class,
                () -> service.applyStatus(order, OrderStatus.DELIVERED));

        assertEquals("Invalid status transition: PENDING -> DELIVERED", exception.getMessage());
        assertEquals(OrderStatus.PENDING, order.getStatus());
        verify(orderRepository, never()).save(any(Order.class));
        verify(notificationService, never()).send(any(), any());
    }

    @Test
    void rejectsModificationOfAlreadyFinalOrderUnderCurrentTransitionRules() {
        Order order = order(OrderStatus.DELIVERED, null);

        IllegalOrderStateException exception = assertThrows(IllegalOrderStateException.class,
                () -> service.applyStatus(order, OrderStatus.CANCELLED));

        assertEquals("Order is DELIVERED and cannot be modified", exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
        verify(notificationService, never()).send(any(), any());
    }

    @Test
    void failedOrderSaveRestoresPreviousStatusAndDoesNotNotify() {
        Order order = order(OrderStatus.PENDING, null);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenThrow(new IllegalStateException("order store unavailable"));

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> service.updateStatus(ORDER_ID, OrderStatus.CONFIRMED));

        assertEquals("order store unavailable", exception.getMessage());
        assertEquals(OrderStatus.PENDING, order.getStatus());
        verify(notificationService, never()).send(any(), any());
    }

    @Test
    void failedDeliverySaveKeepsOrderInTransitAndDriverBusy() {
        Order order = order(OrderStatus.OUT_FOR_DELIVERY, DRIVER_ID);
        Driver driver = driver(DriverStatus.BUSY);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(driver));
        when(orderRepository.save(order)).thenThrow(new IllegalStateException("order store unavailable"));

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> service.updateStatus(ORDER_ID, OrderStatus.DELIVERED));

        assertEquals("order store unavailable", exception.getMessage());
        assertEquals(OrderStatus.OUT_FOR_DELIVERY, order.getStatus());
        assertEquals(DriverStatus.BUSY, driver.getStatus());
        assertEquals(DRIVER_ID, order.getDriverId());
        verify(driverRepository).save(driver);
        verify(notificationService, never()).send(any(), any());
    }

    @Test
    void notificationFailureDoesNotAbortStatusUpdate() {
        Order order = order(OrderStatus.OUT_FOR_DELIVERY, DRIVER_ID);
        Driver driver = driver(DriverStatus.BUSY);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(driver));
        when(orderRepository.save(order)).thenReturn(order);
        doThrow(new IllegalStateException("notification unavailable"))
                .when(notificationService).send(CUSTOMER_ID, "Order #17 has been delivered");

        Order result = assertDoesNotThrow(
                () -> service.updateStatus(ORDER_ID, OrderStatus.DELIVERED));

        assertSame(order, result);
        assertEquals(OrderStatus.DELIVERED, order.getStatus());
        assertEquals(DriverStatus.AVAILABLE, driver.getStatus());
        verify(driverRepository).save(driver);
        verify(orderRepository).save(order);
        verify(notificationService).send(CUSTOMER_ID, "Order #17 has been delivered");
    }

    @Test
    void nullTargetStatusIsRejectedForNonfinalOrderByCurrentTransitionRules() {
        Order order = order(OrderStatus.PENDING, null);

        IllegalOrderStateException exception = assertThrows(IllegalOrderStateException.class,
                () -> service.applyStatus(order, null));

        assertEquals("Invalid status transition: PENDING -> null", exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
        verify(notificationService, never()).send(any(), any());
    }

    private static Order order(OrderStatus status, Long driverId) {
        Order order = new Order(CUSTOMER_ID, 4L,
                Collections.singletonList(new OrderItem(1L, "Test Item", new BigDecimal("10.00"), 1)),
                new Address("Test St", "Test City", 0.0, 0.0));
        order.setId(ORDER_ID);
        order.setStatus(status);
        order.setDriverId(driverId);
        return order;
    }

    private static Driver driver(DriverStatus status) {
        Driver driver = new Driver("Assigned Driver", 0.0, 0.0, 30.0);
        driver.setId(DRIVER_ID);
        driver.setStatus(status);
        return driver;
    }
}

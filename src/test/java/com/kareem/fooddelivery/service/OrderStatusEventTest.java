package com.kareem.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kareem.fooddelivery.exception.IllegalOrderStateException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderItem;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.notification.NotificationService;
import com.kareem.fooddelivery.notification.OrderEvent;
import com.kareem.fooddelivery.notification.OrderEventPublisher;
import com.kareem.fooddelivery.notification.OrderEventType;
import com.kareem.fooddelivery.repository.DriverRepository;
import com.kareem.fooddelivery.repository.OrderRepository;
import java.math.BigDecimal;
import java.util.Collections;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderStatusEventTest {
    private static final Long ORDER_ID = 17L;
    private static final Long CUSTOMER_ID = 8L;

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private DriverRepository driverRepository;
    @Mock
    private OrderEventPublisher eventPublisher;

    private OrderStatusService service;
    private Order order;

    @BeforeEach
    void setUp() {
        service = new OrderStatusService(orderRepository, driverRepository, eventPublisher);
        order = new Order(
                CUSTOMER_ID,
                4L,
                Collections.singletonList(
                        new OrderItem(1L, "Meal", new BigDecimal("10.00"), 1)),
                new Address("Main St", "Test City", 32.0, 35.0));
        order.setId(ORDER_ID);
        order.setStatus(OrderStatus.PENDING);
    }

    @Test
    void successfulTransitionPublishesExactlyOneStatusChangedEvent() {
        when(orderRepository.save(order)).thenReturn(order);

        Order result = service.applyStatus(order, OrderStatus.CONFIRMED);

        assertSame(order, result);
        ArgumentCaptor<OrderEvent> eventCaptor = ArgumentCaptor.forClass(OrderEvent.class);
        verify(eventPublisher, times(1)).notifyObservers(eventCaptor.capture());

        OrderEvent event = eventCaptor.getValue();
        assertSame(order, event.getOrder());
        assertEquals(ORDER_ID, event.getOrder().getId());
        assertEquals(OrderEventType.STATUS_CHANGED, event.getType());
        assertEquals(OrderStatus.PENDING, event.getPreviousStatus());
        assertEquals(OrderStatus.CONFIRMED, event.getNewStatus());
    }

    @Test
    void eventPublicationOccursAfterSuccessfulOrderPersistence() {
        when(orderRepository.save(order)).thenReturn(order);

        service.applyStatus(order, OrderStatus.CONFIRMED);

        InOrder inOrder = inOrder(orderRepository, eventPublisher);
        inOrder.verify(orderRepository).save(order);
        inOrder.verify(eventPublisher).notifyObservers(any(OrderEvent.class));
    }

    @Test
    void saveFailurePreventsStatusChangedEventPublication() {
        when(orderRepository.save(order))
                .thenThrow(new IllegalStateException("order store unavailable"));

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> service.applyStatus(order, OrderStatus.CONFIRMED));

        assertEquals("order store unavailable", exception.getMessage());
        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
        verify(eventPublisher, never()).notifyObservers(any(OrderEvent.class));
    }

    @Test
    void invalidTransitionPublishesNoEvent() {
        IllegalOrderStateException exception = assertThrows(IllegalOrderStateException.class,
                () -> service.applyStatus(order, OrderStatus.DELIVERED));

        assertEquals("Invalid status transition: PENDING -> DELIVERED", exception.getMessage());
        assertEquals(OrderStatus.PENDING, order.getStatus());
        verify(orderRepository, never()).save(any(Order.class));
        verify(eventPublisher, never()).notifyObservers(any(OrderEvent.class));
    }

    @Test
    void modificationOfFinalOrderPublishesNoEvent() {
        order.setStatus(OrderStatus.DELIVERED);

        IllegalOrderStateException exception = assertThrows(IllegalOrderStateException.class,
                () -> service.applyStatus(order, OrderStatus.CANCELLED));

        assertEquals("Order is DELIVERED and cannot be modified", exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
        verify(eventPublisher, never()).notifyObservers(any(OrderEvent.class));
    }

    @Test
    void nullStatusPublishesNoEvent() {
        IllegalOrderStateException exception = assertThrows(IllegalOrderStateException.class,
                () -> service.applyStatus(order, null));

        assertEquals("Invalid status transition: PENDING -> null", exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
        verify(eventPublisher, never()).notifyObservers(any(OrderEvent.class));
    }

    @Test
    void legacyNotificationConstructorStillSendsCustomerStatusMessage() {
        NotificationService notifications = mock(NotificationService.class);
        OrderStatusService legacyService =
                new OrderStatusService(orderRepository, driverRepository, notifications);
        when(orderRepository.save(order)).thenReturn(order);

        legacyService.applyStatus(order, OrderStatus.CONFIRMED);

        verify(orderRepository).save(order);
        verify(notifications).send(
                CUSTOMER_ID,
                "Order #17 status changed to CONFIRMED");
    }

    @Test
    void observerExceptionPropagatesAfterPersistenceWithoutRollback() {
        when(orderRepository.save(order)).thenReturn(order);
        doThrow(new IllegalStateException("observer unavailable"))
                .when(eventPublisher).notifyObservers(any(OrderEvent.class));

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> service.applyStatus(order, OrderStatus.CONFIRMED));

        assertEquals("observer unavailable", exception.getMessage());
        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
        InOrder inOrder = inOrder(orderRepository, eventPublisher);
        inOrder.verify(orderRepository).save(order);
        inOrder.verify(eventPublisher).notifyObservers(any(OrderEvent.class));
    }

    @Test
    void sharedPublisherConstructorRejectsNullPublisher() {
        assertThrows(NullPointerException.class,
                () -> new OrderStatusService(orderRepository, driverRepository,
                        (OrderEventPublisher) null));
    }

    @Test
    void legacyNotificationConstructorRejectsNullNotificationService() {
        assertThrows(NullPointerException.class,
                () -> new OrderStatusService(orderRepository, driverRepository,
                        (NotificationService) null));
    }
}

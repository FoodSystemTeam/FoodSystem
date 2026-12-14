package com.kareem.fooddelivery.notification;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderItem;
import com.kareem.fooddelivery.model.OrderStatus;
import java.math.BigDecimal;
import java.util.Collections;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

class OrderEventPublisherTest {
    private OrderEventPublisher publisher;
    private OrderEvent event;

    @BeforeEach
    void setUp() {
        publisher = new OrderEventPublisher();

        Order order = new Order(
                10L,
                20L,
                Collections.singletonList(
                        new OrderItem(1L, "Meal", new BigDecimal("12.50"), 1)),
                new Address("Main St", "Test City", 32.0, 35.0));
        order.setId(30L);

        event = new OrderEvent(
                order,
                OrderEventType.STATUS_CHANGED,
                OrderStatus.PENDING,
                OrderStatus.CONFIRMED,
                null,
                null);
    }

    @Test
    void subscribedObserverReceivesEventExactlyOnce() {
        OrderObserver observer = mock(OrderObserver.class);
        publisher.subscribe(observer);

        publisher.notifyObservers(event);

        verify(observer, times(1)).onOrderEvent(event);
    }

    @Test
    void multipleObserversReceiveEventInRegistrationOrder() {
        OrderObserver first = mock(OrderObserver.class);
        OrderObserver second = mock(OrderObserver.class);
        publisher.subscribe(first);
        publisher.subscribe(second);

        publisher.notifyObservers(event);

        InOrder inOrder = inOrder(first, second);
        inOrder.verify(first).onOrderEvent(event);
        inOrder.verify(second).onOrderEvent(event);
    }

    @Test
    void subscribingSameObserverTwiceNotifiesItOnlyOnce() {
        OrderObserver observer = mock(OrderObserver.class);
        publisher.subscribe(observer);
        publisher.subscribe(observer);

        publisher.notifyObservers(event);

        verify(observer, times(1)).onOrderEvent(event);
    }

    @Test
    void unsubscribedObserverReceivesNoFurtherEvents() {
        OrderObserver observer = mock(OrderObserver.class);
        publisher.subscribe(observer);
        publisher.unsubscribe(observer);

        publisher.notifyObservers(event);

        verify(observer, never()).onOrderEvent(event);
    }

    @Test
    void subscribeRejectsNullObserver() {
        assertThrows(NullPointerException.class, () -> publisher.subscribe(null));
    }

    @Test
    void notifyObserversRejectsNullEvent() {
        assertThrows(NullPointerException.class, () -> publisher.notifyObservers(null));
    }
}

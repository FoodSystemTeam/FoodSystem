package com.kareem.fooddelivery.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.notification.CustomerNotificationObserver;
import com.kareem.fooddelivery.notification.DriverNotificationObserver;
import com.kareem.fooddelivery.notification.OrderEvent;
import com.kareem.fooddelivery.notification.OrderEventPublisher;
import com.kareem.fooddelivery.notification.OrderEventType;
import com.kareem.fooddelivery.notification.OrderObserver;
import com.kareem.fooddelivery.notification.RestaurantNotificationObserver;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import com.kareem.fooddelivery.repository.InMemoryRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AppContextObserverWiringTest {
    private final AppContext context = AppContext.INSTANCE;
    private final List<OrderEvent> captured = new ArrayList<>();
    private final List<Long> createdOrderIds = new ArrayList<>();
    private OrderObserver captureObserver;

    @BeforeEach
    void setup() {
        captured.clear();
        createdOrderIds.clear();
        context.clearSession();
        context.currentUser = context.auth.login("customer1", "pass123");
        MenuItem item = context.menu.findAll().stream()
                .filter(menuItem -> menuItem.getName().equals("Shawarma"))
                .findFirst()
                .orElseThrow();
        context.selectedRestaurantId = item.getRestaurantId();
        context.basket.add(new OrderItemRequest(item.getId(), 2));

        captureObserver = captured::add;
        context.eventPublisher.subscribe(captureObserver);
    }

    @AfterEach
    void cleanup() {
        if (captureObserver != null) {
            context.eventPublisher.unsubscribe(captureObserver);
        }
        try {
            for (Long orderId : createdOrderIds) {
                context.payments.findByOrderId(orderId).forEach(payment ->
                        removeRecord(context.payments, payment.getId()));
                removeRecord(context.orders, orderId);
            }
        } finally {
            context.clearSession();
        }
    }

    @Test
    void appContextUsesOneSharedPublisherAcrossServices() throws Exception {
        assertSame(context.eventPublisher,
                privateField(context.orderService, "eventPublisher"));
        assertSame(context.eventPublisher,
                privateField(context.statusService, "eventPublisher"));
        assertSame(context.eventPublisher,
                privateField(context.assignment, "eventPublisher"));

        @SuppressWarnings("unchecked")
        List<OrderObserver> observerList =
                (List<OrderObserver>) privateField(context.eventPublisher, "observers");
        assertTrue(observerList.stream()
                .anyMatch(observer -> observer instanceof CustomerNotificationObserver));
        assertTrue(observerList.stream()
                .anyMatch(observer -> observer instanceof RestaurantNotificationObserver));
        assertTrue(observerList.stream()
                .anyMatch(observer -> observer instanceof DriverNotificationObserver));
    }

    @Test
    void actualOrderPlacementPublishesPlacedEventThroughSharedPublisher() {
        Order order = context.orderService.placeOrder(
                context.currentUser.getId(),
                context.selectedRestaurantId,
                List.copyOf(context.basket),
                new Address("Main Street", "Nablus", 32.2211, 35.2544));
        createdOrderIds.add(order.getId());

        assertTrue(order.getId() != null);
        assertEquals(1, captured.stream()
                .filter(event -> event.getType() == OrderEventType.ORDER_PLACED)
                .count());
        OrderEvent event = captured.stream()
                .filter(item -> item.getType() == OrderEventType.ORDER_PLACED)
                .findFirst()
                .orElseThrow();
        assertEquals(order.getId(), event.getOrder().getId());
        assertTrue(event.getRestaurant() != null);
    }

    private static Object privateField(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static void removeRecord(Object repository, Long id) {
        try {
            Field store = InMemoryRepository.class.getDeclaredField("store");
            store.setAccessible(true);
            ((Map<?, ?>) store.get(repository)).remove(id);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(ex);
        }
    }
}

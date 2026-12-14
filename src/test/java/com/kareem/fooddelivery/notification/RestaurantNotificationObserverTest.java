package com.kareem.fooddelivery.notification;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Driver;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderItem;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.repository.RestaurantRepository;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RestaurantNotificationObserverTest {
    private static final Long CUSTOMER_ID = 10L;
    private static final Long ORDER_ID = 30L;
    private static final Long RESTAURANT_ID = 20L;
    private static final Long MANAGER_ID = 40L;

    private NotificationService notifications;
    private RestaurantRepository restaurantRepository;
    private RestaurantNotificationObserver observer;
    private Order order;

    @BeforeEach
    void setUp() {
        notifications = mock(NotificationService.class);
        restaurantRepository = mock(RestaurantRepository.class);
        observer = new RestaurantNotificationObserver(notifications, restaurantRepository);
        order = new Order(
                CUSTOMER_ID,
                RESTAURANT_ID,
                Collections.singletonList(
                        new OrderItem(1L, "Meal", new BigDecimal("12.50"), 1)),
                new Address("Main St", "Test City", 32.0, 35.0));
        order.setId(ORDER_ID);
    }

    @Test
    void orderPlacedSendsManagerNotification() {
        Restaurant restaurant = restaurant(MANAGER_ID);

        observer.onOrderEvent(event(
                OrderEventType.ORDER_PLACED,
                null,
                null,
                null,
                restaurant));

        verify(notifications).send(MANAGER_ID, "Order #30 has been placed");
    }

    @Test
    void statusChangedSendsManagerNotificationWithNewStatus() {
        Restaurant restaurant = restaurant(MANAGER_ID);

        observer.onOrderEvent(event(
                OrderEventType.STATUS_CHANGED,
                OrderStatus.READY,
                OrderStatus.OUT_FOR_DELIVERY,
                null,
                restaurant));

        verify(notifications).send(
                MANAGER_ID,
                "Order #30 status changed to OUT_FOR_DELIVERY");
    }

    @Test
    void driverAssignedSendsManagerNotification() {
        Restaurant restaurant = restaurant(MANAGER_ID);
        Driver driver = new Driver("Layla", 32.0, 35.0, 40.0);

        observer.onOrderEvent(event(
                OrderEventType.DRIVER_ASSIGNED,
                null,
                null,
                driver,
                restaurant));

        verify(notifications).send(
                MANAGER_ID,
                "Driver Layla has been assigned to Order #30");
    }

    @Test
    void eventRestaurantIsUsedWithoutRepositoryLookup() {
        Restaurant restaurant = restaurant(MANAGER_ID);
        RestaurantNotificationObserver eventOnlyObserver =
                new RestaurantNotificationObserver(notifications, restaurantRepository);

        eventOnlyObserver.onOrderEvent(event(
                OrderEventType.ORDER_PLACED,
                null,
                null,
                null,
                restaurant));

        verify(restaurantRepository, never()).findById(any());
        verify(notifications).send(MANAGER_ID, "Order #30 has been placed");
    }

    @Test
    void missingEventRestaurantFallsBackToRepository() {
        Restaurant restaurant = restaurant(MANAGER_ID);
        when(restaurantRepository.findById(RESTAURANT_ID))
                .thenReturn(Optional.of(restaurant));

        observer.onOrderEvent(event(
                OrderEventType.ORDER_PLACED,
                null,
                null,
                null,
                null));

        verify(restaurantRepository).findById(RESTAURANT_ID);
        verify(notifications).send(MANAGER_ID, "Order #30 has been placed");
    }

    @Test
    void missingEventRestaurantAndMissingRepositoryRestaurantProduceNoNotification() {
        when(restaurantRepository.findById(RESTAURANT_ID))
                .thenReturn(Optional.empty());

        observer.onOrderEvent(event(
                OrderEventType.STATUS_CHANGED,
                OrderStatus.PENDING,
                OrderStatus.CONFIRMED,
                null,
                null));

        verify(restaurantRepository).findById(RESTAURANT_ID);
        verifyNoInteractions(notifications);
    }

    @Test
    void missingRestaurantWithoutRepositoryProduceNoNotification() {
        RestaurantNotificationObserver observerWithoutRepository =
                new RestaurantNotificationObserver(notifications);

        observerWithoutRepository.onOrderEvent(event(
                OrderEventType.ORDER_PLACED,
                null,
                null,
                null,
                null));

        verifyNoInteractions(notifications);
    }

    @Test
    void restaurantWithoutManagerIdProducesNoNotification() {
        Restaurant restaurant = restaurant(null);

        observer.onOrderEvent(event(
                OrderEventType.DRIVER_ASSIGNED,
                null,
                null,
                new Driver("Layla", 32.0, 35.0, 40.0),
                restaurant));

        verify(restaurantRepository, never()).findById(any());
        verifyNoInteractions(notifications);
    }

    @Test
    void driverAssignedWithMissingDriverProducesNoNotification() {
        Restaurant restaurant = restaurant(MANAGER_ID);

        observer.onOrderEvent(event(
                OrderEventType.DRIVER_ASSIGNED,
                null,
                null,
                null,
                restaurant));

        verifyNoInteractions(notifications);
    }

    @Test
    void constructorRejectsNullNotificationService() {
        assertThrows(NullPointerException.class,
                () -> new RestaurantNotificationObserver(null));
        assertThrows(NullPointerException.class,
                () -> new RestaurantNotificationObserver(null, restaurantRepository));
    }

    private static Restaurant restaurant(Long managerId) {
        return new Restaurant(
                "Test Restaurant",
                true,
                32.0,
                35.0,
                5.0,
                new BigDecimal("10.00"),
                managerId);
    }

    private OrderEvent event(OrderEventType type,
                             OrderStatus previousStatus,
                             OrderStatus newStatus,
                             Driver driver,
                             Restaurant restaurant) {
        return new OrderEvent(order, type, previousStatus, newStatus, driver, restaurant);
    }
}

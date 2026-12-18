package com.kareem.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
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

import com.kareem.fooddelivery.exception.DriverUnavailableException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Driver;
import com.kareem.fooddelivery.model.DriverStatus;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderItem;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.notification.NotificationService;
import com.kareem.fooddelivery.notification.OrderEvent;
import com.kareem.fooddelivery.notification.OrderEventPublisher;
import com.kareem.fooddelivery.notification.OrderEventType;
import com.kareem.fooddelivery.repository.DriverRepository;
import com.kareem.fooddelivery.repository.OrderRepository;
import com.kareem.fooddelivery.repository.RestaurantRepository;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeliveryAssignmentEventTest {
    private static final Long ORDER_ID = 11L;
    private static final Long CUSTOMER_ID = 7L;
    private static final Long RESTAURANT_ID = 3L;
    private static final Long DRIVER_ID = 23L;
    private static final Address DELIVERY_ADDRESS =
            new Address("Delivery St", "Test City", 0.0, 0.01);

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private RestaurantRepository restaurantRepository;
    @Mock
    private DriverRepository driverRepository;
    @Mock
    private OrderEventPublisher eventPublisher;

    private DeliveryAssignmentService service;
    private Order order;
    private Restaurant restaurant;
    private Driver eligibleDriver;

    @BeforeEach
    void setUp() {
        service = new DeliveryAssignmentService(
                orderRepository, restaurantRepository, driverRepository, eventPublisher);
        order = new Order(
                CUSTOMER_ID,
                RESTAURANT_ID,
                Collections.singletonList(
                        new OrderItem(1L, "Test Item", new BigDecimal("10.00"), 2)),
                DELIVERY_ADDRESS);
        order.setId(ORDER_ID);
        order.setStatus(OrderStatus.PENDING);
        restaurant = new Restaurant(
                "Test Restaurant", true, 0.0, 0.0, 5.0, BigDecimal.ZERO);
        restaurant.setId(RESTAURANT_ID);
        eligibleDriver = new Driver("Eligible", 0.0, 0.0, 30.0);
        eligibleDriver.setId(DRIVER_ID);
    }

    @Test
    void successfulAssignmentPublishesExactlyOneDriverAssignedEvent() {
        stubAssignableOrder();
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(eligibleDriver));
        when(driverRepository.save(eligibleDriver)).thenReturn(eligibleDriver);
        when(orderRepository.save(order)).thenReturn(order);

        Order result = service.assignDriver(ORDER_ID, DRIVER_ID);

        assertSame(order, result);
        assertEquals(DRIVER_ID, result.getDriverId());
        assertEquals(DriverStatus.BUSY, eligibleDriver.getStatus());
        ArgumentCaptor<OrderEvent> eventCaptor = ArgumentCaptor.forClass(OrderEvent.class);
        verify(eventPublisher, times(1)).notifyObservers(eventCaptor.capture());

        OrderEvent event = eventCaptor.getValue();
        assertSame(order, event.getOrder());
        assertEquals(ORDER_ID, event.getOrder().getId());
        assertSame(eligibleDriver, event.getDriver());
        assertSame(restaurant, event.getRestaurant());
        assertEquals(OrderEventType.DRIVER_ASSIGNED, event.getType());
    }

    @Test
    void eventPublicationOccursAfterBothAssignmentSaves() {
        stubAssignableOrder();
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(eligibleDriver));
        when(driverRepository.save(eligibleDriver)).thenReturn(eligibleDriver);
        when(orderRepository.save(order)).thenReturn(order);

        service.assignDriver(ORDER_ID, DRIVER_ID);

        InOrder inOrder = inOrder(driverRepository, orderRepository, eventPublisher);
        inOrder.verify(driverRepository).save(eligibleDriver);
        inOrder.verify(orderRepository).save(order);
        inOrder.verify(eventPublisher).notifyObservers(any(OrderEvent.class));
    }

    @Test
    void driverSaveFailurePreventsAssignmentEventPublication() {
        stubAssignableOrder();
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(eligibleDriver));
        when(driverRepository.save(eligibleDriver))
                .thenThrow(new IllegalStateException("driver store unavailable"));

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> service.assignDriver(ORDER_ID, DRIVER_ID));

        assertEquals("driver store unavailable", exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
        verify(eventPublisher, never()).notifyObservers(any(OrderEvent.class));
    }

    @Test
    void orderSaveFailureRollsBackAssignmentAndPublishesNoEvent() {
        stubAssignableOrder();
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(eligibleDriver));
        when(driverRepository.save(eligibleDriver)).thenReturn(eligibleDriver);
        when(orderRepository.save(order))
                .thenThrow(new IllegalStateException("order store unavailable"));

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> service.assignDriver(ORDER_ID, DRIVER_ID));

        assertEquals("order store unavailable", exception.getMessage());
        assertEquals(DriverStatus.AVAILABLE, eligibleDriver.getStatus());
        assertNull(order.getDriverId());
        verify(eventPublisher, never()).notifyObservers(any(OrderEvent.class));
    }

    @Test
    void ineligibleDriverPublishesNoAssignmentEvent() {
        stubAssignableOrder();
        Driver unable = unableDriver();
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(unable));

        assertThrows(DriverUnavailableException.class,
                () -> service.assignDriver(ORDER_ID, DRIVER_ID));

        verify(driverRepository, never()).save(any(Driver.class));
        verify(orderRepository, never()).save(any(Order.class));
        verify(eventPublisher, never()).notifyObservers(any(OrderEvent.class));
    }

    @Test
    void busyDriverPublishesNoAssignmentEvent() {
        stubAssignableOrder();
        eligibleDriver.setStatus(DriverStatus.BUSY);
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(eligibleDriver));

        assertThrows(DriverUnavailableException.class,
                () -> service.assignDriver(ORDER_ID, DRIVER_ID));

        verify(driverRepository, never()).save(any(Driver.class));
        verify(orderRepository, never()).save(any(Order.class));
        verify(eventPublisher, never()).notifyObservers(any(OrderEvent.class));
    }

    @Test
    void legacyNotificationConstructorStillSendsCustomerAssignmentMessage() {
        NotificationService notifications = mock(NotificationService.class);
        DeliveryAssignmentService legacyService = new DeliveryAssignmentService(
                orderRepository, restaurantRepository, driverRepository, notifications);
        stubAssignableOrder();
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(eligibleDriver));
        when(driverRepository.save(eligibleDriver)).thenReturn(eligibleDriver);
        when(orderRepository.save(order)).thenReturn(order);

        legacyService.assignDriver(ORDER_ID, DRIVER_ID);

        verify(notifications).send(
                CUSTOMER_ID,
                "Driver Eligible has been assigned to order #11");
    }

    @Test
    void observerExceptionPropagatesAfterAssignmentPersistenceWithoutRollback() {
        stubAssignableOrder();
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(eligibleDriver));
        when(driverRepository.save(eligibleDriver)).thenReturn(eligibleDriver);
        when(orderRepository.save(order)).thenReturn(order);
        doThrow(new IllegalStateException("observer unavailable"))
                .when(eventPublisher).notifyObservers(any(OrderEvent.class));

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> service.assignDriver(ORDER_ID, DRIVER_ID));

        assertEquals("observer unavailable", exception.getMessage());
        assertEquals(DriverStatus.BUSY, eligibleDriver.getStatus());
        assertEquals(DRIVER_ID, order.getDriverId());
        InOrder inOrder = inOrder(driverRepository, orderRepository, eventPublisher);
        inOrder.verify(driverRepository).save(eligibleDriver);
        inOrder.verify(orderRepository).save(order);
        inOrder.verify(eventPublisher).notifyObservers(any(OrderEvent.class));
    }

    @Test
    void sharedPublisherConstructorRejectsNullPublisher() {
        assertThrows(NullPointerException.class,
                () -> new DeliveryAssignmentService(
                        orderRepository,
                        restaurantRepository,
                        driverRepository,
                        (OrderEventPublisher) null));
    }

    @Test
    void legacyNotificationConstructorRejectsNullNotificationService() {
        assertThrows(NullPointerException.class,
                () -> new DeliveryAssignmentService(
                        orderRepository,
                        restaurantRepository,
                        driverRepository,
                        (NotificationService) null));
    }

    private void stubAssignableOrder() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));
        when(restaurantRepository.findById(RESTAURANT_ID)).thenReturn(Optional.of(restaurant));
    }

    private Driver unableDriver() {
        Driver unable = new Driver("Ineligible", 0.0, 0.0, 30.0) {
            @Override
            public boolean canDeliver(double tripDistanceKm, int itemCount) {
                return false;
            }
        };
        unable.setId(DRIVER_ID);
        return unable;
    }
}

package com.kareem.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kareem.fooddelivery.exception.DriverUnavailableException;
import com.kareem.fooddelivery.exception.IllegalOrderStateException;
import com.kareem.fooddelivery.exception.NoDriverAvailableException;
import com.kareem.fooddelivery.exception.NotFoundException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Driver;
import com.kareem.fooddelivery.model.DriverStatus;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderItem;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.notification.NotificationService;
import com.kareem.fooddelivery.repository.DriverRepository;
import com.kareem.fooddelivery.repository.OrderRepository;
import com.kareem.fooddelivery.repository.RestaurantRepository;
import com.kareem.fooddelivery.strategy.driver.DriverSelectionStrategy;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeliveryAssignmentServiceTest {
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
    private NotificationService notificationService;
    @Mock
    private DriverSelectionStrategy strategy;

    private DeliveryAssignmentService service;
    private Order order;
    private Restaurant restaurant;
    private Driver eligibleDriver;

    @BeforeEach
    void setUp() {
        service = new DeliveryAssignmentService(
                orderRepository, restaurantRepository, driverRepository, notificationService);
        order = order(ORDER_ID, OrderStatus.PENDING, null);
        restaurant = restaurant();
        eligibleDriver = driver(DRIVER_ID, "Eligible", 0.0, 0.0, true);
    }

    @Test
    void manualAssignmentMarksDriverBusyPersistsBothEntitiesAndNotifiesCustomer() {
        stubOrderAndRestaurant();
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(eligibleDriver));

        Order result = service.assignDriver(ORDER_ID, DRIVER_ID);

        assertSame(order, result);
        assertEquals(DriverStatus.BUSY, eligibleDriver.getStatus());
        assertEquals(DRIVER_ID, order.getDriverId());
        verify(driverRepository).save(eligibleDriver);
        verify(orderRepository).save(order);
        verify(notificationService).send(CUSTOMER_ID,
                "Driver Eligible has been assigned to order #11");
    }

    @Test
    void automaticAssignmentPassesOnlyAvailableEligibleDriversAndPersistsAssignment() {
        stubOrderAndRestaurant();
        Driver busy = driver(24L, "Busy", 0.0, 0.0, false);
        Driver unable = unableDriver(25L, "Unable", 0.0, 0.0);
        when(driverRepository.findAvailable()).thenReturn(Arrays.asList(eligibleDriver, busy, unable));
        when(strategy.select(anyList(), same(restaurant), same(DELIVERY_ADDRESS)))
                .thenAnswer(invocation -> {
                    List<Driver> candidates = invocation.getArgument(0);
                    return candidates.equals(Collections.singletonList(eligibleDriver))
                            ? Optional.of(eligibleDriver) : Optional.empty();
                });

        Order result = service.assignDriver(ORDER_ID, strategy);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Driver>> candidates = ArgumentCaptor.forClass(List.class);
        verify(strategy).select(candidates.capture(), same(restaurant), same(DELIVERY_ADDRESS));
        assertEquals(Collections.singletonList(eligibleDriver), candidates.getValue());
        assertSame(order, result);
        assertEquals(DriverStatus.BUSY, eligibleDriver.getStatus());
        assertEquals(DRIVER_ID, order.getDriverId());
        verify(driverRepository).save(eligibleDriver);
        verify(orderRepository).save(order);
        verify(notificationService).send(CUSTOMER_ID,
                "Driver Eligible has been assigned to order #11");
    }

    @Test
    void manualAssignmentRejectsNonexistentOrder() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.empty());

        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> service.assignDriver(ORDER_ID, DRIVER_ID));

        assertEquals("Order not found: 11", exception.getMessage());
        verify(restaurantRepository, never()).findById(any());
        verify(driverRepository, never()).save(any(Driver.class));
    }

    @Test
    void manualAssignmentRejectsNonexistentRestaurant() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));
        when(restaurantRepository.findById(RESTAURANT_ID)).thenReturn(Optional.empty());

        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> service.assignDriver(ORDER_ID, DRIVER_ID));

        assertEquals("Restaurant not found: 3", exception.getMessage());
        verify(driverRepository, never()).findById(any());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void manualAssignmentRejectsNonexistentDriver() {
        stubOrderAndRestaurant();
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.empty());

        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> service.assignDriver(ORDER_ID, DRIVER_ID));

        assertEquals("Driver not found: 23", exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
        verify(notificationService, never()).send(any(), any());
    }

    @Test
    void manualAssignmentRejectsBusyDriver() {
        stubOrderAndRestaurant();
        Driver busy = driver(DRIVER_ID, "Busy", 0.0, 0.0, false);
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(busy));

        DriverUnavailableException exception = assertThrows(DriverUnavailableException.class,
                () -> service.assignDriver(ORDER_ID, DRIVER_ID));

        assertEquals("Driver is not available: Busy", exception.getMessage());
        verify(driverRepository, never()).save(any(Driver.class));
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void manualAssignmentRejectsDriverThatCannotHandleDistanceOrQuantity() {
        stubOrderAndRestaurant();
        Driver unable = unableDriver(DRIVER_ID, "Unable", 0.0, 0.0);
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(unable));

        DriverUnavailableException exception = assertThrows(DriverUnavailableException.class,
                () -> service.assignDriver(ORDER_ID, DRIVER_ID));

        assertEquals("Driver cannot handle this delivery: Unable", exception.getMessage());
        verify(driverRepository, never()).save(any(Driver.class));
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void automaticAssignmentRejectsWhenNoAvailableDriversCanDeliver() {
        stubOrderAndRestaurant();
        when(driverRepository.findAvailable()).thenReturn(
                Collections.singletonList(unableDriver(25L, "Unable", 0.0, 0.0)));
        when(strategy.select(anyList(), same(restaurant), same(DELIVERY_ADDRESS)))
                .thenReturn(Optional.empty());

        NoDriverAvailableException exception = assertThrows(NoDriverAvailableException.class,
                () -> service.assignDriver(ORDER_ID, strategy));

        assertEquals("No eligible driver is available", exception.getMessage());
        verify(strategy).select(Collections.<Driver>emptyList(), restaurant, DELIVERY_ADDRESS);
        verify(driverRepository, never()).save(any(Driver.class));
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void automaticAssignmentRejectsNullStrategyBeforeLoadingOrder() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.assignDriver(ORDER_ID, (DriverSelectionStrategy) null));

        assertEquals("Selection strategy is required", exception.getMessage());
        verify(orderRepository, never()).findById(any());
    }

    @Test
    void automaticAssignmentRejectsStrategyReturningEmpty() {
        stubOrderAndRestaurant();
        when(driverRepository.findAvailable()).thenReturn(Collections.singletonList(eligibleDriver));
        when(strategy.select(anyList(), same(restaurant), same(DELIVERY_ADDRESS)))
                .thenReturn(Optional.empty());

        assertThrows(NoDriverAvailableException.class, () -> service.assignDriver(ORDER_ID, strategy));

        verify(driverRepository, never()).save(any(Driver.class));
        verify(orderRepository, never()).save(any(Order.class));
        verify(notificationService, never()).send(any(), any());
    }

    @Test
    void automaticAssignmentRejectsDriverNotPresentInEligibleCandidates() {
        stubOrderAndRestaurant();
        when(driverRepository.findAvailable()).thenReturn(Collections.singletonList(eligibleDriver));
        Driver outsideCandidates = driver(99L, "Outside candidates", 0.0, 0.0, false);
        when(strategy.select(anyList(), same(restaurant), same(DELIVERY_ADDRESS)))
                .thenReturn(Optional.of(outsideCandidates));

        assertThrows(DriverUnavailableException.class,
                () -> service.assignDriver(ORDER_ID, strategy));

        assertNull(order.getDriverId());
        verify(driverRepository, never()).save(outsideCandidates);
        verify(orderRepository, never()).save(any(Order.class));
        verify(notificationService, never()).send(any(), any());
    }

    @Test
    void assignmentRejectsOrderAlreadyAssignedToDriver() {
        order.setDriverId(99L);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        IllegalOrderStateException exception = assertThrows(IllegalOrderStateException.class,
                () -> service.assignDriver(ORDER_ID, DRIVER_ID));

        assertEquals("Order already has a driver", exception.getMessage());
        verify(restaurantRepository, never()).findById(any());
        verify(driverRepository, never()).findById(any());
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"CANCELLED", "DELIVERED"})
    void assignmentRejectsCancelledOrDeliveredOrder(OrderStatus status) {
        order.setStatus(status);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        IllegalOrderStateException exception = assertThrows(IllegalOrderStateException.class,
                () -> service.assignDriver(ORDER_ID, DRIVER_ID));

        assertEquals("Cannot assign a driver to a " + status + " order", exception.getMessage());
        verify(restaurantRepository, never()).findById(any());
        verify(driverRepository, never()).findById(any());
    }

    @Test
    void orderSaveFailureLeavesDriverBusyAndOrderAssociatedInMemory() {
        stubOrderAndRestaurant();
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(eligibleDriver));
        when(orderRepository.save(order)).thenThrow(new IllegalStateException("order store unavailable"));

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> service.assignDriver(ORDER_ID, DRIVER_ID));

        assertEquals("order store unavailable", exception.getMessage());
        assertEquals(DriverStatus.BUSY, eligibleDriver.getStatus());
        assertEquals(DRIVER_ID, order.getDriverId());
        verify(driverRepository).save(eligibleDriver);
        verify(notificationService, never()).send(any(), any());
    }

    @Test
    void notificationFailureOccursAfterDriverAndOrderAreSaved() {
        stubOrderAndRestaurant();
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(eligibleDriver));
        doThrow(new IllegalStateException("notification unavailable"))
                .when(notificationService).send(CUSTOMER_ID, "Driver Eligible has been assigned to order #11");

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> service.assignDriver(ORDER_ID, DRIVER_ID));

        assertEquals("notification unavailable", exception.getMessage());
        assertEquals(DriverStatus.BUSY, eligibleDriver.getStatus());
        assertEquals(DRIVER_ID, order.getDriverId());
        verify(driverRepository).save(eligibleDriver);
        verify(orderRepository).save(order);
        verify(notificationService).send(CUSTOMER_ID,
                "Driver Eligible has been assigned to order #11");
    }

    private void stubOrderAndRestaurant() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));
        when(restaurantRepository.findById(RESTAURANT_ID)).thenReturn(Optional.of(restaurant));
    }

    private static Order order(Long id, OrderStatus status, Long driverId) {
        Order result = new Order(CUSTOMER_ID, RESTAURANT_ID,
                Arrays.asList(new OrderItem(1L, "Test Item", new BigDecimal("10.00"), 2)),
                DELIVERY_ADDRESS);
        result.setId(id);
        result.setStatus(status);
        result.setDriverId(driverId);
        return result;
    }

    private static Restaurant restaurant() {
        return new Restaurant("Test Restaurant", true, 0.0, 0.0, 5.0, BigDecimal.ZERO);
    }

    private static Driver driver(Long id, String name, double latitude, double longitude, boolean available) {
        Driver driver = new Driver(name, latitude, longitude, 30.0);
        driver.setId(id);
        if (!available) {
            driver.setStatus(DriverStatus.BUSY);
        }
        return driver;
    }

    private static Driver unableDriver(Long id, String name, double latitude, double longitude) {
        Driver driver = new Driver(name, latitude, longitude, 30.0) {
            @Override
            public boolean canDeliver(double tripDistanceKm, int itemCount) {
                return false;
            }
        };
        driver.setId(id);
        return driver;
    }
}

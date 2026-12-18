package com.kareem.fooddelivery.service;

import com.kareem.fooddelivery.exception.DriverUnavailableException;
import com.kareem.fooddelivery.exception.IllegalOrderStateException;
import com.kareem.fooddelivery.exception.NoDriverAvailableException;
import com.kareem.fooddelivery.exception.NotFoundException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Driver;
import com.kareem.fooddelivery.model.DriverStatus;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.notification.NotificationService;
import com.kareem.fooddelivery.notification.CustomerNotificationObserver;
import com.kareem.fooddelivery.notification.OrderEvent;
import com.kareem.fooddelivery.notification.OrderEventPublisher;
import com.kareem.fooddelivery.notification.OrderEventType;
import com.kareem.fooddelivery.repository.DriverRepository;
import com.kareem.fooddelivery.repository.OrderRepository;
import com.kareem.fooddelivery.repository.RestaurantRepository;
import com.kareem.fooddelivery.strategy.driver.DriverSelectionStrategy;
import com.kareem.fooddelivery.util.DistanceCalculator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Assigns an eligible driver manually or by selection strategy, persists the
 * assignment, and publishes an assignment event after both saves succeed.
 */
public class DeliveryAssignmentService {
    /** Orders to load and update. */
    private final OrderRepository orderRepository;
    /** Restaurants used to calculate the route. */
    private final RestaurantRepository restaurantRepository;
    /** Drivers to select and mark busy. */
    private final DriverRepository driverRepository;
    /** Receives persisted assignment events. */
    private final OrderEventPublisher eventPublisher;

    /**
     * Creates a legacy assignment service with customer notifications.
     *
     * @param orderRepository order storage
     * @param restaurantRepository restaurant storage
     * @param driverRepository driver storage
     * @param notificationService customer notification transport
     * @throws NullPointerException if the notification service is null
     */
    public DeliveryAssignmentService(OrderRepository orderRepository, RestaurantRepository restaurantRepository,
                                     DriverRepository driverRepository, NotificationService notificationService) {
        this(orderRepository, restaurantRepository, driverRepository, customerPublisher(notificationService));
    }

    /**
     * Creates an assignment service using a caller-configured publisher.
     *
     * @param orderRepository order storage
     * @param restaurantRepository restaurant storage
     * @param driverRepository driver storage
     * @param eventPublisher shared event publisher
     * @throws NullPointerException if the publisher is null
     */
    public DeliveryAssignmentService(OrderRepository orderRepository, RestaurantRepository restaurantRepository,
                                     DriverRepository driverRepository, OrderEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.restaurantRepository = restaurantRepository;
        this.driverRepository = driverRepository;
        this.eventPublisher = java.util.Objects.requireNonNull(eventPublisher, "eventPublisher");
    }

    /**
     * Creates the customer-only publisher used by the legacy constructor.
     *
     * @param notifications customer notification transport
     * @return configured publisher
     * @throws NullPointerException if notifications is null
     */
    private static OrderEventPublisher customerPublisher(NotificationService notifications) {
        OrderEventPublisher publisher = new OrderEventPublisher();
        publisher.subscribe(new CustomerNotificationObserver(notifications));
        return publisher;
    }

    /**
     * Assigns a specific available and eligible driver.
     *
     * @param orderId order identifier
     * @param driverId requested driver identifier
     * @return updated order
     * @throws NotFoundException if the order, restaurant, or driver is absent
     * @throws IllegalOrderStateException if the order is final or already assigned
     * @throws DriverUnavailableException if the driver is busy or ineligible
     */
    public Order assignDriver(Long orderId, Long driverId) {
        Order order = loadAssignableOrder(orderId);
        Restaurant restaurant = loadRestaurant(order);
        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() -> new NotFoundException("Driver not found: " + driverId));
        if (!driver.isAvailable()) {
            throw new DriverUnavailableException("Driver is not available: " + driver.getName());
        }
        if (!isEligible(driver, restaurant, order)) {
            throw new DriverUnavailableException("Driver cannot handle this delivery: " + driver.getName());
        }
        return assign(order, driver, restaurant);
    }

    /**
     * Filters available eligible drivers and assigns the strategy's choice.
     *
     * @param orderId order identifier
     * @param strategy driver selection policy
     * @return updated order
     * @throws IllegalArgumentException if strategy is null
     * @throws NotFoundException if the order or restaurant is absent
     * @throws IllegalOrderStateException if the order is final or already assigned
     * @throws NoDriverAvailableException if no eligible driver is selected
     * @throws DriverUnavailableException if the selected driver is ineligible
     */
    public Order assignDriver(Long orderId, DriverSelectionStrategy strategy) {
        if (strategy == null) {
            throw new IllegalArgumentException("Selection strategy is required");
        }
        Order order = loadAssignableOrder(orderId);
        Restaurant restaurant = loadRestaurant(order);
        List<Driver> eligible = driverRepository.findAvailable().stream()
                .filter(d -> isEligible(d, restaurant, order))
                .collect(Collectors.toList());
        Driver chosen = strategy.select(eligible, restaurant, order.getDeliveryAddress())
                .orElseThrow(() -> new NoDriverAvailableException("No eligible driver is available"));
        boolean fromEligibleList = eligible.stream()
                .anyMatch(d -> d.getId() != null && d.getId().equals(chosen.getId()));
        if (!fromEligibleList || !isEligible(chosen, restaurant, order)) {
            throw new DriverUnavailableException("Selected driver is not eligible: " + chosen.getName());
        }
        return assign(order, chosen, restaurant);
    }

    /**
     * Checks availability and vehicle limits for the full pickup and delivery route.
     *
     * @param driver candidate driver
     * @param restaurant pickup location
     * @param order delivery order
     * @return true if the driver can take the trip
     */
    private boolean isEligible(Driver driver, Restaurant restaurant, Order order) {
        Address to = order.getDeliveryAddress();
        double pickupKm = DistanceCalculator.distanceKm(driver.getLatitude(), driver.getLongitude(),
                restaurant.getLatitude(), restaurant.getLongitude());
        double deliveryKm = DistanceCalculator.distanceKm(restaurant.getLatitude(), restaurant.getLongitude(),
                to.getLatitude(), to.getLongitude());
        return driver.isAvailable() && driver.canDeliver(pickupKm + deliveryKm, order.getTotalQuantity());
    }

    /**
     * Persists an assignment, then publishes its event.
     *
     * @param order order to update
     * @param driver chosen driver
     * @param restaurant pickup restaurant
     * @return updated order
     */
    private Order assign(Order order, Driver driver, Restaurant restaurant) {
        DriverStatus previousDriverStatus = driver.getStatus();
        Long previousDriverId = order.getDriverId();
        try {
            driver.setStatus(DriverStatus.BUSY);
            driverRepository.save(driver);
            order.setDriverId(driver.getId());
            orderRepository.save(order);
        } catch (RuntimeException failure) {
            PersistenceRollback.restore(failure, () -> order.setDriverId(previousDriverId));
            PersistenceRollback.restore(failure, () -> driver.setStatus(previousDriverStatus));
            throw failure;
        }
        eventPublisher.notifyObservers(new OrderEvent(order, OrderEventType.DRIVER_ASSIGNED,
                null, null, driver, restaurant));
        return order;
    }

    /**
     * Loads an order and checks that it may receive an assignment.
     *
     * @param orderId order identifier
     * @return assignable order
     * @throws NotFoundException if the order does not exist
     * @throws IllegalOrderStateException if final or already assigned
     */
    private Order loadAssignableOrder(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException(ServiceMessages.ORDER_NOT_FOUND + orderId));
        if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.DELIVERED) {
            throw new IllegalOrderStateException("Cannot assign a driver to a " + order.getStatus() + " order");
        }
        if (order.getDriverId() != null) {
            throw new IllegalOrderStateException("Order already has a driver");
        }
        return order;
    }

    /**
     * Loads the restaurant associated with an order.
     *
     * @param order order whose restaurant is needed
     * @return associated restaurant
     * @throws NotFoundException if the restaurant does not exist
     */
    private Restaurant loadRestaurant(Order order) {
        return restaurantRepository.findById(order.getRestaurantId())
                .orElseThrow(() -> new NotFoundException(ServiceMessages.RESTAURANT_NOT_FOUND + order.getRestaurantId()));
    }
}

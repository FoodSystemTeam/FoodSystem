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
import com.kareem.fooddelivery.repository.DriverRepository;
import com.kareem.fooddelivery.repository.OrderRepository;
import com.kareem.fooddelivery.repository.RestaurantRepository;
import com.kareem.fooddelivery.strategy.driver.DriverSelectionStrategy;
import com.kareem.fooddelivery.util.DistanceCalculator;
import java.util.List;
import java.util.stream.Collectors;

/** US3.1 assign driver, US3.2 smart selection, US3.4 "driver assigned" notification. */
public class DeliveryAssignmentService {
    private final OrderRepository orderRepository;
    private final RestaurantRepository restaurantRepository;
    private final DriverRepository driverRepository;
    private final NotificationService notificationService;

    public DeliveryAssignmentService(OrderRepository orderRepository, RestaurantRepository restaurantRepository,
                                     DriverRepository driverRepository, NotificationService notificationService) {
        this.orderRepository = orderRepository;
        this.restaurantRepository = restaurantRepository;
        this.driverRepository = driverRepository;
        this.notificationService = notificationService;
    }

    /** Manual assignment of a specific driver. */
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
        return assign(order, driver);
    }

    /** Automatic assignment: eligible drivers are filtered first, then the strategy picks one. */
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
        return assign(order, chosen);
    }

    private boolean isEligible(Driver driver, Restaurant restaurant, Order order) {
        Address to = order.getDeliveryAddress();
        double pickupKm = DistanceCalculator.distanceKm(driver.getLatitude(), driver.getLongitude(),
                restaurant.getLatitude(), restaurant.getLongitude());
        double deliveryKm = DistanceCalculator.distanceKm(restaurant.getLatitude(), restaurant.getLongitude(),
                to.getLatitude(), to.getLongitude());
        return driver.isAvailable() && driver.canDeliver(pickupKm + deliveryKm, order.getTotalQuantity());
    }

    private Order assign(Order order, Driver driver) {
        driver.setStatus(DriverStatus.BUSY);
        driverRepository.save(driver);
        order.setDriverId(driver.getId());
        orderRepository.save(order);
        notificationService.send(order.getCustomerId(),
                "Driver " + driver.getName() + " has been assigned to order #" + order.getId());
        return order;
    }

    private Order loadAssignableOrder(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order not found: " + orderId));
        if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.DELIVERED) {
            throw new IllegalOrderStateException("Cannot assign a driver to a " + order.getStatus() + " order");
        }
        if (order.getDriverId() != null) {
            throw new IllegalOrderStateException("Order already has a driver");
        }
        return order;
    }

    private Restaurant loadRestaurant(Order order) {
        return restaurantRepository.findById(order.getRestaurantId())
                .orElseThrow(() -> new NotFoundException("Restaurant not found: " + order.getRestaurantId()));
    }
}

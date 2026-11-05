package com.kareem.fooddelivery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kareem.fooddelivery.exception.NoDriverAvailableException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.BicycleDriver;
import com.kareem.fooddelivery.model.CarDriver;
import com.kareem.fooddelivery.model.Driver;
import com.kareem.fooddelivery.model.DriverStatus;
import com.kareem.fooddelivery.model.ElectricVehicleDriver;
import com.kareem.fooddelivery.model.MotorcycleDriver;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderItem;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.notification.NotificationService;
import com.kareem.fooddelivery.repository.InMemoryDriverRepository;
import com.kareem.fooddelivery.repository.InMemoryOrderRepository;
import com.kareem.fooddelivery.repository.InMemoryRestaurantRepository;
import com.kareem.fooddelivery.service.DeliveryAssignmentService;
import com.kareem.fooddelivery.strategy.driver.FastestDriverStrategy;
import com.kareem.fooddelivery.strategy.driver.NearestDriverStrategy;
import com.kareem.fooddelivery.util.DistanceCalculator;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class Sprint5DriverAssignmentIntegrationTest {
    @Test
    void nearestStrategyFiltersCloserBicycleThatCannotCarryOrderQuantity() {
        Fixture fixture = new Fixture(new Address("Delivery", "Test City", 0.0, 0.01), 6);
        BicycleDriver closerBicycle = fixture.addDriver(new BicycleDriver("Close Bicycle", 0.0, 0.001));
        MotorcycleDriver eligibleMotorcycle =
                fixture.addDriver(new MotorcycleDriver("Eligible Motorcycle", 0.0, 0.04));
        Order order = fixture.createOrder();

        double bicycleRouteKm = routeKm(closerBicycle, fixture.restaurant, order.getDeliveryAddress());
        double motorcycleRouteKm = routeKm(eligibleMotorcycle, fixture.restaurant, order.getDeliveryAddress());
        assertTrue(bicycleRouteKm < BicycleDriver.MAX_TRIP_KM);
        assertFalse(closerBicycle.canDeliver(bicycleRouteKm, order.getTotalQuantity()));
        assertTrue(eligibleMotorcycle.canDeliver(motorcycleRouteKm, order.getTotalQuantity()));

        Order assigned = fixture.assignmentService().assignDriver(order.getId(), new NearestDriverStrategy());

        assertSame(order, assigned);
        assertAssignmentPersisted(fixture, order, eligibleMotorcycle, "Eligible Motorcycle");
    }

    @Test
    void nearestStrategyAcceptsMotorcycleAtMaximumItemCapacityAndAssignsIt() {
        Fixture fixture = new Fixture(new Address("Nearby Delivery", "Test City", 0.0, 0.01), 10);
        MotorcycleDriver motorcycle =
                fixture.addDriver(new MotorcycleDriver("Capacity Motorcycle", 0.0, 0.005));
        Order order = fixture.createOrder();

        double routeKm = routeKm(motorcycle, fixture.restaurant, order.getDeliveryAddress());
        assertEquals(10, order.getTotalQuantity());
        assertTrue(routeKm < MotorcycleDriver.MAX_TRIP_KM);
        assertTrue(motorcycle.canDeliver(routeKm, order.getTotalQuantity()));

        fixture.assignmentService().assignDriver(order.getId(), new NearestDriverStrategy());

        assertAssignmentPersisted(fixture, order, motorcycle, "Capacity Motorcycle");
    }

    @Test
    void nearestStrategySelectsCarWhenFullRouteExceedsMotorcycleDistanceLimit() {
        Fixture fixture = new Fixture(new Address("Long Delivery", "Test City", 0.0, 0.14), 2);
        MotorcycleDriver motorcycle =
                fixture.addDriver(new MotorcycleDriver("Near Motorcycle", 0.0, 0.0));
        CarDriver car = fixture.addDriver(new CarDriver("Long Route Car", 0.0, 0.0));
        Order order = fixture.createOrder();

        double motorcycleRouteKm = routeKm(motorcycle, fixture.restaurant, order.getDeliveryAddress());
        double carRouteKm = routeKm(car, fixture.restaurant, order.getDeliveryAddress());
        assertTrue(motorcycleRouteKm > MotorcycleDriver.MAX_TRIP_KM);
        assertFalse(motorcycle.canDeliver(motorcycleRouteKm, order.getTotalQuantity()));
        assertTrue(carRouteKm <= CarDriver.MAX_TRIP_KM);
        assertTrue(car.canDeliver(carRouteKm, order.getTotalQuantity()));

        fixture.assignmentService().assignDriver(order.getId(), new NearestDriverStrategy());

        assertAssignmentPersisted(fixture, order, car, "Long Route Car");
    }

    @Test
    void assignsElectricVehicleWhenFullRouteFitsConfiguredBatteryRange() {
        Fixture fixture = new Fixture(new Address("EV Delivery", "Test City", 0.0, 0.025), 3);
        ElectricVehicleDriver electricVehicle =
                fixture.addDriver(new ElectricVehicleDriver("Range EV", 0.0, 0.01, 4.0));
        Order order = fixture.createOrder();

        double pickupKm = DistanceCalculator.distanceKm(electricVehicle.getLatitude(),
                electricVehicle.getLongitude(), fixture.restaurant.getLatitude(),
                fixture.restaurant.getLongitude());
        double deliveryKm = DistanceCalculator.distanceKm(fixture.restaurant.getLatitude(),
                fixture.restaurant.getLongitude(), order.getDeliveryAddress().getLatitude(),
                order.getDeliveryAddress().getLongitude());
        double totalRouteKm = pickupKm + deliveryKm;
        assertTrue(pickupKm > 0.0);
        assertTrue(deliveryKm > 0.0);
        assertTrue(totalRouteKm > deliveryKm);
        assertTrue(totalRouteKm <= electricVehicle.getBatteryRangeKm());
        assertTrue(electricVehicle.canDeliver(totalRouteKm, order.getTotalQuantity()));

        fixture.assignmentService().assignDriver(order.getId(), new NearestDriverStrategy());

        assertAssignmentPersisted(fixture, order, electricVehicle, "Range EV");
    }

    @Test
    void fastestStrategyChoosesFastestAmongRealEligibleVehicleDrivers() {
        Fixture fixture = new Fixture(new Address("Delivery", "Test City", 0.0, 0.02), 3);
        BicycleDriver closeAndEligible = fixture.addDriver(
                new BicycleDriver("Close Slow Bicycle", 0.0, 0.001));
        MotorcycleDriver fartherAndEligible = fixture.addDriver(
                new MotorcycleDriver("Farther Fast Motorcycle", 0.0, 0.01));
        Order order = fixture.createOrder();

        double bicycleRouteKm = routeKm(closeAndEligible, fixture.restaurant, order.getDeliveryAddress());
        double motorcycleRouteKm = routeKm(fartherAndEligible, fixture.restaurant, order.getDeliveryAddress());
        assertTrue(closeAndEligible.canDeliver(bicycleRouteKm, order.getTotalQuantity()));
        assertTrue(fartherAndEligible.canDeliver(motorcycleRouteKm, order.getTotalQuantity()));

        fixture.assignmentService().assignDriver(order.getId(), new FastestDriverStrategy());

        assertAssignmentPersisted(fixture, order, fartherAndEligible, "Farther Fast Motorcycle");
        assertEquals(DriverStatus.AVAILABLE, fixture.driverRepository.findById(closeAndEligible.getId())
                .orElseThrow(() -> new AssertionError("Bicycle was not persisted")).getStatus());
    }

    @Test
    void busyCloserDriverIsExcludedAndAvailableEligibleDriverIsAssigned() {
        Fixture fixture = new Fixture(new Address("Delivery", "Test City", 0.0, 0.01), 2);
        CarDriver busyCloser = fixture.addDriver(new CarDriver("Busy Closer", 0.0, 0.0));
        busyCloser.setStatus(DriverStatus.BUSY);
        fixture.driverRepository.save(busyCloser);
        CarDriver availableCar = fixture.addDriver(new CarDriver("Available Car", 0.0, 0.02));
        Order order = fixture.createOrder();

        fixture.assignmentService().assignDriver(order.getId(), new NearestDriverStrategy());

        assertAssignmentPersisted(fixture, order, availableCar, "Available Car");
        assertEquals(DriverStatus.BUSY, fixture.driverRepository.findById(busyCloser.getId())
                .orElseThrow(() -> new AssertionError("Busy driver was not persisted")).getStatus());
        assertTrue(fixture.notifications.messages().stream()
                .noneMatch(message -> message.contains("Busy Closer")));
    }

    @Test
    void rejectsAssignmentWhenNoAvailableDriverMeetsFullRouteAndCapacityLimits() {
        Fixture fixture = new Fixture(new Address("Long Delivery", "Test City", 0.0, 0.14), 11);
        MotorcycleDriver availableMotorcycle =
                fixture.addDriver(new MotorcycleDriver("Out of Range Motorcycle", 0.0, 0.0));
        CarDriver busyCar = fixture.addDriver(new CarDriver("Busy Capable Car", 0.0, 0.0));
        busyCar.setStatus(DriverStatus.BUSY);
        fixture.driverRepository.save(busyCar);
        Order order = fixture.createOrder();

        assertTrue(routeKm(availableMotorcycle, fixture.restaurant, order.getDeliveryAddress())
                > MotorcycleDriver.MAX_TRIP_KM);

        assertThrows(NoDriverAvailableException.class,
                () -> fixture.assignmentService().assignDriver(order.getId(), new NearestDriverStrategy()));

        Order persistedOrder = fixture.orderRepository.findById(order.getId())
                .orElseThrow(() -> new AssertionError("Order was not persisted"));
        assertNull(persistedOrder.getDriverId());
        assertEquals(OrderStatus.PENDING, persistedOrder.getStatus());
        assertEquals(DriverStatus.AVAILABLE, fixture.driverRepository.findById(availableMotorcycle.getId())
                .orElseThrow(() -> new AssertionError("Motorcycle was not persisted")).getStatus());
        assertEquals(DriverStatus.BUSY, fixture.driverRepository.findById(busyCar.getId())
                .orElseThrow(() -> new AssertionError("Car was not persisted")).getStatus());
        assertTrue(fixture.notifications.messages().isEmpty());
    }

    private static double routeKm(Driver driver, Restaurant restaurant, Address deliveryAddress) {
        double pickupKm = DistanceCalculator.distanceKm(driver.getLatitude(), driver.getLongitude(),
                restaurant.getLatitude(), restaurant.getLongitude());
        double deliveryKm = DistanceCalculator.distanceKm(restaurant.getLatitude(), restaurant.getLongitude(),
                deliveryAddress.getLatitude(), deliveryAddress.getLongitude());
        return pickupKm + deliveryKm;
    }

    private static void assertAssignmentPersisted(Fixture fixture, Order order, Driver expectedDriver,
                                                  String expectedDriverName) {
        Order persistedOrder = fixture.orderRepository.findById(order.getId())
                .orElseThrow(() -> new AssertionError("Assigned order was not persisted"));
        Driver persistedDriver = fixture.driverRepository.findById(expectedDriver.getId())
                .orElseThrow(() -> new AssertionError("Assigned driver was not persisted"));

        assertEquals(expectedDriver.getId(), order.getDriverId());
        assertEquals(expectedDriver.getId(), persistedOrder.getDriverId());
        assertEquals(DriverStatus.BUSY, expectedDriver.getStatus());
        assertEquals(DriverStatus.BUSY, persistedDriver.getStatus());
        assertSame(expectedDriver, persistedDriver);
        assertEquals(Collections.singletonList("Driver " + expectedDriverName
                + " has been assigned to order #" + order.getId()), fixture.notifications.messages());
        assertEquals(Collections.singletonList(order.getCustomerId()), fixture.notifications.userIds());
    }

    private static final class Fixture {
        private final InMemoryDriverRepository driverRepository = new InMemoryDriverRepository();
        private final InMemoryOrderRepository orderRepository = new InMemoryOrderRepository();
        private final InMemoryRestaurantRepository restaurantRepository = new InMemoryRestaurantRepository();
        private final RecordingNotificationService notifications = new RecordingNotificationService();
        private final Restaurant restaurant = restaurantRepository.save(
                new Restaurant("Assignment Restaurant", true, 0.0, 0.0, 100.0, BigDecimal.ZERO));
        private final Address deliveryAddress;
        private final int itemQuantity;

        private Fixture(Address deliveryAddress, int itemQuantity) {
            this.deliveryAddress = deliveryAddress;
            this.itemQuantity = itemQuantity;
        }

        private <T extends Driver> T addDriver(T driver) {
            driverRepository.save(driver);
            return driver;
        }

        private Order createOrder() {
            Order order = new Order(73L, restaurant.getId(),
                    Collections.singletonList(new OrderItem(1L, "Meal", BigDecimal.ONE, itemQuantity)),
                    deliveryAddress);
            return orderRepository.save(order);
        }

        private DeliveryAssignmentService assignmentService() {
            return new DeliveryAssignmentService(orderRepository, restaurantRepository,
                    driverRepository, notifications);
        }
    }

    private static final class RecordingNotificationService implements NotificationService {
        private final List<String> messages = new ArrayList<>();
        private final List<Long> userIds = new ArrayList<>();

        @Override
        public void send(Long userId, String message) {
            userIds.add(userId);
            messages.add(message);
        }

        private List<String> messages() {
            return messages;
        }

        private List<Long> userIds() {
            return userIds;
        }
    }
}

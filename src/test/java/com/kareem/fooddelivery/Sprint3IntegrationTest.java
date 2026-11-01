package com.kareem.fooddelivery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.exception.DriverUnavailableException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Driver;
import com.kareem.fooddelivery.model.DriverStatus;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.model.Role;
import com.kareem.fooddelivery.model.User;
import com.kareem.fooddelivery.notification.NotificationService;
import com.kareem.fooddelivery.repository.InMemoryDriverRepository;
import com.kareem.fooddelivery.repository.InMemoryMenuItemRepository;
import com.kareem.fooddelivery.repository.InMemoryOrderRepository;
import com.kareem.fooddelivery.repository.InMemoryRestaurantRepository;
import com.kareem.fooddelivery.repository.InMemoryUserRepository;
import com.kareem.fooddelivery.service.DeliveryAssignmentService;
import com.kareem.fooddelivery.service.OrderService;
import com.kareem.fooddelivery.service.OrderStatusService;
import com.kareem.fooddelivery.service.OrderValidator;
import com.kareem.fooddelivery.strategy.driver.FastestDriverStrategy;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class Sprint3IntegrationTest {
    private InMemoryUserRepository userRepository;
    private InMemoryRestaurantRepository restaurantRepository;
    private InMemoryMenuItemRepository menuItemRepository;
    private InMemoryOrderRepository orderRepository;
    private InMemoryDriverRepository driverRepository;
    private RecordingNotificationService notifications;
    private OrderService orderService;
    private OrderStatusService orderStatusService;
    private DeliveryAssignmentService assignmentService;
    private User customer;
    private Restaurant restaurant;
    private MenuItem menuItem;
    private Address deliveryAddress;
    private Driver driver;

    @BeforeEach
    void setUp() {
        userRepository = new InMemoryUserRepository();
        restaurantRepository = new InMemoryRestaurantRepository();
        menuItemRepository = new InMemoryMenuItemRepository();
        orderRepository = new InMemoryOrderRepository();
        driverRepository = new InMemoryDriverRepository();
        notifications = new RecordingNotificationService();

        customer = userRepository.save(
                new User("sprint3-customer", "hash", "Sprint Three Customer", Role.CUSTOMER));
        restaurant = restaurantRepository.save(new Restaurant("Sprint Three Grill", true,
                32.2211, 35.2544, 5.0, new BigDecimal("0.00")));
        menuItem = menuItemRepository.save(
                new MenuItem(restaurant.getId(), "Meal", new BigDecimal("12.50"), true));
        deliveryAddress = new Address("Delivery St", "Nablus", 32.2230, 35.2560);
        driver = driverRepository.save(new Driver(
                "Test Driver", restaurant.getLatitude(), restaurant.getLongitude(), 35.0));

        orderStatusService = new OrderStatusService(orderRepository, driverRepository, notifications);
        orderService = new OrderService(userRepository, restaurantRepository, orderRepository,
                new OrderValidator(menuItemRepository), orderStatusService);
        assignmentService = new DeliveryAssignmentService(
                orderRepository, restaurantRepository, driverRepository, notifications);
    }

    @Test
    void placesAssignsAndDeliversOrderThroughAllPermittedStatusTransitions() {
        Order placed = orderService.placeOrder(customer.getId(), restaurant.getId(),
                Collections.singletonList(new OrderItemRequest(menuItem.getId(), 2)), deliveryAddress);

        assertEquals(1L, placed.getId());
        assertEquals(OrderStatus.PENDING, placed.getStatus());
        assertEquals(new BigDecimal("25.00"), placed.getTotal());
        assertEquals(placed, orderRepository.findById(placed.getId()).orElse(null));

        assignmentService.assignDriver(placed.getId(), driver.getId());
        Order assigned = orderRepository.findById(placed.getId()).orElse(null);
        Driver assignedDriver = driverRepository.findById(driver.getId()).orElse(null);
        assertNotNull(assigned);
        assertNotNull(assignedDriver);
        assertEquals(driver.getId(), assigned.getDriverId());
        assertEquals(DriverStatus.BUSY, assignedDriver.getStatus());

        for (OrderStatus status : Arrays.asList(
                OrderStatus.CONFIRMED,
                OrderStatus.PREPARING,
                OrderStatus.READY,
                OrderStatus.OUT_FOR_DELIVERY,
                OrderStatus.DELIVERED)) {
            orderStatusService.updateStatus(placed.getId(), status);
        }

        Order delivered = orderRepository.findById(placed.getId()).orElse(null);
        Driver availableDriver = driverRepository.findById(driver.getId()).orElse(null);
        assertNotNull(delivered);
        assertNotNull(availableDriver);
        assertEquals(OrderStatus.DELIVERED, delivered.getStatus());
        assertEquals(DriverStatus.AVAILABLE, availableDriver.getStatus());
        assertEquals(Arrays.asList(
                "Driver Test Driver has been assigned to order #1",
                "Order #1 status changed to CONFIRMED",
                "Order #1 status changed to PREPARING",
                "Order #1 status changed to READY",
                "Order #1 is out for delivery",
                "Order #1 has been delivered"), notifications.messages());
        assertEquals(Arrays.asList(
                customer.getId(), customer.getId(), customer.getId(),
                customer.getId(), customer.getId(), customer.getId()), notifications.userIds());
    }

    @Test
    void cancellingAssignedOrderPersistsCancellationAndReleasesDriver() {
        Order placed = placeOrder();
        assignmentService.assignDriver(placed.getId(), driver.getId());

        Order cancelled = orderService.cancelOrder(placed.getId());

        assertEquals(OrderStatus.CANCELLED, cancelled.getStatus());
        assertEquals(OrderStatus.CANCELLED,
                orderRepository.findById(placed.getId()).orElseThrow(
                        () -> new AssertionError("Cancelled order was not persisted")).getStatus());
        assertEquals(DriverStatus.AVAILABLE,
                driverRepository.findById(driver.getId()).orElseThrow(
                        () -> new AssertionError("Driver was not persisted")).getStatus());
        assertEquals(Arrays.asList(
                "Driver Test Driver has been assigned to order #1",
                "Order #1 status changed to CANCELLED"), notifications.messages());
    }

    @Test
    void automaticAssignmentUsesRealFastestStrategyAndPersistsChosenDriver() {
        Driver fartherButFaster = driverRepository.save(new Driver(
                "Faster Driver", 32.2212, 35.2544, 60.0));
        Order placed = placeOrder();

        Order result = assignmentService.assignDriver(placed.getId(), new FastestDriverStrategy());

        assertEquals(placed.getId(), result.getId());
        assertEquals(fartherButFaster.getId(), result.getDriverId());
        assertEquals(fartherButFaster.getId(),
                orderRepository.findById(placed.getId()).orElse(null).getDriverId());
        assertEquals(DriverStatus.BUSY,
                driverRepository.findById(fartherButFaster.getId()).orElse(null).getStatus());
        assertEquals(DriverStatus.AVAILABLE,
                driverRepository.findById(driver.getId()).orElse(null).getStatus());
        assertEquals(Collections.singletonList(
                "Driver Faster Driver has been assigned to order #1"), notifications.messages());
    }

    @Test
    void rejectedAssignmentToBusyDriverDoesNotAlterOrderOrEmitAssignmentNotification() {
        Order placed = placeOrder();
        driver.setStatus(DriverStatus.BUSY);
        driverRepository.save(driver);

        assertThrows(DriverUnavailableException.class,
                () -> assignmentService.assignDriver(placed.getId(), driver.getId()));

        Order persisted = orderRepository.findById(placed.getId()).orElse(null);
        assertNotNull(persisted);
        assertNullDriverId(persisted);
        assertEquals(OrderStatus.PENDING, persisted.getStatus());
        assertEquals(DriverStatus.BUSY,
                driverRepository.findById(driver.getId()).orElse(null).getStatus());
        assertTrue(notifications.messages().isEmpty());
    }

    private Order placeOrder() {
        return orderService.placeOrder(customer.getId(), restaurant.getId(),
                Collections.singletonList(new OrderItemRequest(menuItem.getId(), 2)), deliveryAddress);
    }

    private static void assertNullDriverId(Order order) {
        assertNull(order.getDriverId());
    }

    private static final class RecordingNotificationService implements NotificationService {
        private final List<Long> userIds = new ArrayList<>();
        private final List<String> messages = new ArrayList<>();

        @Override
        public void send(Long userId, String message) {
            userIds.add(userId);
            messages.add(message);
        }

        private List<Long> userIds() {
            return userIds;
        }

        private List<String> messages() {
            return messages;
        }
    }
}

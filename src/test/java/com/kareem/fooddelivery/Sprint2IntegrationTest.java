package com.kareem.fooddelivery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.exception.InvalidOrderException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.model.Role;
import com.kareem.fooddelivery.model.User;
import com.kareem.fooddelivery.repository.InMemoryMenuItemRepository;
import com.kareem.fooddelivery.repository.InMemoryOrderRepository;
import com.kareem.fooddelivery.repository.InMemoryRestaurantRepository;
import com.kareem.fooddelivery.repository.InMemoryUserRepository;
import com.kareem.fooddelivery.service.OrderService;
import com.kareem.fooddelivery.service.OrderValidator;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class Sprint2IntegrationTest {
    private InMemoryUserRepository userRepository;
    private InMemoryRestaurantRepository restaurantRepository;
    private InMemoryMenuItemRepository menuItemRepository;
    private InMemoryOrderRepository orderRepository;
    private OrderService orderService;
    private User customer;
    private Restaurant restaurant;
    private MenuItem shawarma;
    private MenuItem falafel;
    private Address deliveryAddress;

    @BeforeEach
    void setUp() {
        userRepository = new InMemoryUserRepository();
        restaurantRepository = new InMemoryRestaurantRepository();
        menuItemRepository = new InMemoryMenuItemRepository();
        orderRepository = new InMemoryOrderRepository();

        customer = userRepository.save(
                new User("sprint2-customer", "test-hash", "Sprint Two Customer", Role.CUSTOMER));
        restaurant = restaurantRepository.save(new Restaurant("Sprint Two Grill", true,
                32.2211, 35.2544, 5.0, new BigDecimal("20.00")));
        shawarma = menuItemRepository.save(
                new MenuItem(restaurant.getId(), "Shawarma", new BigDecimal("12.50"), true));
        falafel = menuItemRepository.save(
                new MenuItem(restaurant.getId(), "Falafel Plate", new BigDecimal("8.00"), true));
        orderService = new OrderService(userRepository, restaurantRepository, orderRepository,
                new OrderValidator(menuItemRepository));
        deliveryAddress = new Address("Rafidia St", "Nablus", 32.2230, 35.2560);
    }

    @Test
    void placesAndRetrievesValidOrderWithPersistedDetails() {
        List<OrderItemRequest> requests = Arrays.asList(
                new OrderItemRequest(shawarma.getId(), 2),
                new OrderItemRequest(falafel.getId(), 1));

        Order placed = orderService.placeOrder(customer.getId(), restaurant.getId(), requests, deliveryAddress);
        Order persisted = orderRepository.findById(placed.getId()).orElseThrow(
                () -> new AssertionError("Placed order was not persisted"));

        assertNotNull(placed.getId());
        assertEquals(1L, placed.getId());
        assertEquals(customer.getId(), persisted.getCustomerId());
        assertEquals(restaurant.getId(), persisted.getRestaurantId());
        assertEquals(OrderStatus.PENDING, persisted.getStatus());
        assertEquals(2, persisted.getItems().size());
        assertEquals(shawarma.getId(), persisted.getItems().get(0).getMenuItemId());
        assertEquals(2, persisted.getItems().get(0).getQuantity());
        assertEquals(falafel.getId(), persisted.getItems().get(1).getMenuItemId());
        assertEquals(1, persisted.getItems().get(1).getQuantity());
        assertEquals(new BigDecimal("33.00"), persisted.getTotal());
        assertEquals(1, orderRepository.findAll().size());
    }

    @Test
    void cancellationPersistsCancelledStatusForPlacedPendingOrder() {
        Order placed = orderService.placeOrder(customer.getId(), restaurant.getId(),
                Arrays.asList(new OrderItemRequest(shawarma.getId(), 2)), deliveryAddress);

        Order cancelled = orderService.cancelOrder(placed.getId());
        Order persisted = orderRepository.findById(placed.getId()).orElseThrow(
                () -> new AssertionError("Cancelled order was not persisted"));

        assertEquals(OrderStatus.CANCELLED, cancelled.getStatus());
        assertEquals(OrderStatus.CANCELLED, persisted.getStatus());
        assertEquals(1, orderRepository.findAll().size());
    }

    @Test
    void rejectedOrderWithInvalidQuantityIsNotPersisted() {
        InvalidOrderException exception = assertThrows(InvalidOrderException.class,
                () -> orderService.placeOrder(customer.getId(), restaurant.getId(),
                        Arrays.asList(new OrderItemRequest(shawarma.getId(), 0)), deliveryAddress));

        assertEquals("Quantity must be greater than zero", exception.getMessage());
        assertEquals(Collections.emptyList(), orderRepository.findAll());
    }
}

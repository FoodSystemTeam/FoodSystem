package com.kareem.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.exception.DeliveryPolicyException;
import com.kareem.fooddelivery.exception.IllegalOrderStateException;
import com.kareem.fooddelivery.exception.InvalidOrderException;
import com.kareem.fooddelivery.exception.NotFoundException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderItem;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.model.Role;
import com.kareem.fooddelivery.model.User;
import com.kareem.fooddelivery.repository.MenuItemRepository;
import com.kareem.fooddelivery.repository.OrderRepository;
import com.kareem.fooddelivery.repository.RestaurantRepository;
import com.kareem.fooddelivery.repository.UserRepository;
import com.kareem.fooddelivery.util.DistanceCalculator;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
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
class OrderServiceTest {
    private static final Long CUSTOMER_ID = 1L;
    private static final Long RESTAURANT_ID = 10L;
    private static final Long ORDER_ID = 42L;
    private static final Address NEARBY_ADDRESS = new Address("Rafidia St", "Nablus", 32.001, 35.0);

    @Mock
    private UserRepository userRepository;
    @Mock
    private RestaurantRepository restaurantRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private MenuItemRepository menuItemRepository;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(userRepository, restaurantRepository, orderRepository,
                new OrderValidator(menuItemRepository));
    }

    @Test
    void placeOrder_savesValidCustomerOrderWithPendingStatusAndExpectedDetails() {
        stubCustomer(Role.CUSTOMER);
        stubRestaurant(openRestaurant(5.0, new BigDecimal("20.00")));
        stubMenuItem(menuItem(1L, RESTAURANT_ID, "Shawarma", "12.50", true));
        stubMenuItem(menuItem(2L, RESTAURANT_ID, "Falafel Plate", "8.00", true));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setId(ORDER_ID);
            return order;
        });

        Order result = orderService.placeOrder(CUSTOMER_ID, RESTAURANT_ID,
                Arrays.asList(request(1L, 2), request(2L, 1)), NEARBY_ADDRESS);

        ArgumentCaptor<Order> savedOrder = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(savedOrder.capture());
        Order persisted = savedOrder.getValue();
        assertSame(persisted, result);
        assertEquals(ORDER_ID, result.getId());
        assertEquals(CUSTOMER_ID, result.getCustomerId());
        assertEquals(RESTAURANT_ID, result.getRestaurantId());
        assertEquals(OrderStatus.PENDING, result.getStatus());
        assertSame(NEARBY_ADDRESS, result.getDeliveryAddress());
        assertEquals(2, result.getItems().size());
        assertEquals(1L, result.getItems().get(0).getMenuItemId());
        assertEquals("Shawarma", result.getItems().get(0).getName());
        assertEquals(2, result.getItems().get(0).getQuantity());
        assertEquals(new BigDecimal("12.50"), result.getItems().get(0).getUnitPrice());
        assertEquals(new BigDecimal("25.00"), result.getItems().get(0).getSubtotal());
        assertEquals(2L, result.getItems().get(1).getMenuItemId());
        assertEquals("Falafel Plate", result.getItems().get(1).getName());
        assertEquals(1, result.getItems().get(1).getQuantity());
        assertEquals(new BigDecimal("8.00"), result.getItems().get(1).getSubtotal());
        assertEquals(new BigDecimal("33.00"), result.getTotal());
    }

    @Test
    void placeOrder_rejectsManagerAndDoesNotSaveOrder() {
        stubCustomer(Role.MANAGER);

        InvalidOrderException exception = assertThrows(InvalidOrderException.class,
                () -> orderService.placeOrder(CUSTOMER_ID, RESTAURANT_ID,
                        Arrays.asList(request(1L, 1)), NEARBY_ADDRESS));

        assertEquals("Only customers can place orders", exception.getMessage());
        verify(restaurantRepository, never()).findById(any());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void placeOrder_rejectsNonexistentCustomerAndDoesNotSaveOrder() {
        when(userRepository.findById(CUSTOMER_ID)).thenReturn(Optional.empty());

        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> orderService.placeOrder(CUSTOMER_ID, RESTAURANT_ID,
                        Arrays.asList(request(1L, 1)), NEARBY_ADDRESS));

        assertEquals("User not found: 1", exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void placeOrder_rejectsNonexistentRestaurantAndDoesNotSaveOrder() {
        stubCustomer(Role.CUSTOMER);
        when(restaurantRepository.findById(RESTAURANT_ID)).thenReturn(Optional.empty());

        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> orderService.placeOrder(CUSTOMER_ID, RESTAURANT_ID,
                        Arrays.asList(request(1L, 1)), NEARBY_ADDRESS));

        assertEquals("Restaurant not found: 10", exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void placeOrder_rejectsClosedRestaurantAndDoesNotSaveOrder() {
        stubCustomer(Role.CUSTOMER);
        stubRestaurant(closedRestaurant());

        InvalidOrderException exception = assertThrows(InvalidOrderException.class,
                () -> orderService.placeOrder(CUSTOMER_ID, RESTAURANT_ID,
                        Arrays.asList(request(1L, 1)), NEARBY_ADDRESS));

        assertEquals("Restaurant is closed", exception.getMessage());
        verify(menuItemRepository, never()).findById(any());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void placeOrder_rejectsNullItemListAndDoesNotSaveOrder() {
        stubCustomer(Role.CUSTOMER);
        stubRestaurant(openRestaurant(5.0, BigDecimal.ZERO));

        InvalidOrderException exception = assertThrows(InvalidOrderException.class,
                () -> orderService.placeOrder(CUSTOMER_ID, RESTAURANT_ID, null, NEARBY_ADDRESS));

        assertEquals("Order must contain at least one item", exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void placeOrder_rejectsEmptyItemListAndDoesNotSaveOrder() {
        stubCustomer(Role.CUSTOMER);
        stubRestaurant(openRestaurant(5.0, BigDecimal.ZERO));

        assertThrows(InvalidOrderException.class,
                () -> orderService.placeOrder(CUSTOMER_ID, RESTAURANT_ID,
                        Collections.<OrderItemRequest>emptyList(), NEARBY_ADDRESS));

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void placeOrder_rejectsZeroQuantityAndDoesNotSaveOrder() {
        stubCustomer(Role.CUSTOMER);
        stubRestaurant(openRestaurant(5.0, BigDecimal.ZERO));

        InvalidOrderException exception = assertThrows(InvalidOrderException.class,
                () -> orderService.placeOrder(CUSTOMER_ID, RESTAURANT_ID,
                        Arrays.asList(request(1L, 0)), NEARBY_ADDRESS));

        assertEquals("Quantity must be greater than zero", exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void placeOrder_rejectsNegativeQuantityAndDoesNotSaveOrder() {
        stubCustomer(Role.CUSTOMER);
        stubRestaurant(openRestaurant(5.0, BigDecimal.ZERO));

        assertThrows(InvalidOrderException.class,
                () -> orderService.placeOrder(CUSTOMER_ID, RESTAURANT_ID,
                        Arrays.asList(request(1L, -2)), NEARBY_ADDRESS));

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void placeOrder_rejectsNonexistentMenuItemAndDoesNotSaveOrder() {
        stubCustomer(Role.CUSTOMER);
        stubRestaurant(openRestaurant(5.0, BigDecimal.ZERO));
        when(menuItemRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(InvalidOrderException.class,
                () -> orderService.placeOrder(CUSTOMER_ID, RESTAURANT_ID,
                        Arrays.asList(request(99L, 1)), NEARBY_ADDRESS));

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void placeOrder_rejectsUnavailableMenuItemAndDoesNotSaveOrder() {
        stubCustomer(Role.CUSTOMER);
        stubRestaurant(openRestaurant(5.0, BigDecimal.ZERO));
        stubMenuItem(menuItem(3L, RESTAURANT_ID, "Unavailable", "12.50", false));

        assertThrows(InvalidOrderException.class,
                () -> orderService.placeOrder(CUSTOMER_ID, RESTAURANT_ID,
                        Arrays.asList(request(3L, 1)), NEARBY_ADDRESS));

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void placeOrder_rejectsItemFromAnotherRestaurantAndDoesNotSaveOrder() {
        stubCustomer(Role.CUSTOMER);
        stubRestaurant(openRestaurant(5.0, BigDecimal.ZERO));
        stubMenuItem(menuItem(4L, 20L, "Other restaurant item", "9.00", true));

        assertThrows(InvalidOrderException.class,
                () -> orderService.placeOrder(CUSTOMER_ID, RESTAURANT_ID,
                        Arrays.asList(request(4L, 1)), NEARBY_ADDRESS));

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void placeOrder_rejectsNullDeliveryAddressAndDoesNotSaveOrder() {
        stubCustomer(Role.CUSTOMER);
        stubRestaurant(openRestaurant(5.0, BigDecimal.ZERO));
        stubMenuItem(menuItem(1L, RESTAURANT_ID, "Shawarma", "12.50", true));

        assertThrows(DeliveryPolicyException.class,
                () -> orderService.placeOrder(CUSTOMER_ID, RESTAURANT_ID,
                        Arrays.asList(request(1L, 1)), null));

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void placeOrder_rejectsInvalidDeliveryAddressAndDoesNotSaveOrder() {
        stubCustomer(Role.CUSTOMER);
        stubRestaurant(openRestaurant(5.0, BigDecimal.ZERO));
        stubMenuItem(menuItem(1L, RESTAURANT_ID, "Shawarma", "12.50", true));
        Address blankStreet = new Address(" ", "Nablus", 32.001, 35.0);

        DeliveryPolicyException exception = assertThrows(DeliveryPolicyException.class,
                () -> orderService.placeOrder(CUSTOMER_ID, RESTAURANT_ID,
                        Arrays.asList(request(1L, 1)), blankStreet));

        assertEquals("Invalid delivery address", exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void placeOrder_rejectsAddressOutsideDeliveryRadiusAndDoesNotSaveOrder() {
        stubCustomer(Role.CUSTOMER);
        stubRestaurant(openRestaurant(1.0, BigDecimal.ZERO));
        stubMenuItem(menuItem(1L, RESTAURANT_ID, "Shawarma", "12.50", true));
        Address farAddress = new Address("Far St", "Nablus", 33.0, 35.0);

        DeliveryPolicyException exception = assertThrows(DeliveryPolicyException.class,
                () -> orderService.placeOrder(CUSTOMER_ID, RESTAURANT_ID,
                        Arrays.asList(request(1L, 1)), farAddress));

        assertEquals("Address is outside the delivery zone", exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void placeOrder_rejectsTotalBelowRestaurantMinimumAndDoesNotSaveOrder() {
        stubCustomer(Role.CUSTOMER);
        stubRestaurant(openRestaurant(5.0, new BigDecimal("20.00")));
        stubMenuItem(menuItem(1L, RESTAURANT_ID, "Shawarma", "12.50", true));

        DeliveryPolicyException exception = assertThrows(DeliveryPolicyException.class,
                () -> orderService.placeOrder(CUSTOMER_ID, RESTAURANT_ID,
                        Arrays.asList(request(1L, 1)), NEARBY_ADDRESS));

        assertEquals("Order is below the minimum order value of 20.00", exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void placeOrder_acceptsOrderExactlyAtMinimumValue() {
        stubCustomer(Role.CUSTOMER);
        stubRestaurant(openRestaurant(5.0, new BigDecimal("20.00")));
        stubMenuItem(menuItem(5L, RESTAURANT_ID, "Minimum order item", "20.00", true));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Order result = orderService.placeOrder(CUSTOMER_ID, RESTAURANT_ID,
                Arrays.asList(request(5L, 1)), NEARBY_ADDRESS);

        assertEquals(new BigDecimal("20.00"), result.getTotal());
        assertEquals(OrderStatus.PENDING, result.getStatus());
        verify(orderRepository).save(result);
    }

    @Test
    void placeOrder_acceptsAddressExactlyAtDeliveryRadiusBoundary() {
        Address boundaryAddress = new Address("Boundary St", "Nablus", 32.01, 35.0);
        double radius = DistanceCalculator.distanceKm(32.0, 35.0,
                boundaryAddress.getLatitude(), boundaryAddress.getLongitude());
        stubCustomer(Role.CUSTOMER);
        stubRestaurant(openRestaurant(radius, new BigDecimal("20.00")));
        stubMenuItem(menuItem(2L, RESTAURANT_ID, "Falafel Plate", "8.00", true));
        stubMenuItem(menuItem(1L, RESTAURANT_ID, "Shawarma", "12.50", true));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Order result = orderService.placeOrder(CUSTOMER_ID, RESTAURANT_ID,
                Arrays.asList(request(1L, 1), request(2L, 1)), boundaryAddress);

        assertEquals(new BigDecimal("20.50"), result.getTotal());
        verify(orderRepository).save(result);
    }

    @Test
    void getOrder_returnsExistingOrder() {
        Order expected = order(ORDER_ID, OrderStatus.PENDING);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(expected));

        Order result = orderService.getOrder(ORDER_ID);

        assertSame(expected, result);
        verify(orderRepository).findById(ORDER_ID);
    }

    @Test
    void getOrder_rejectsNonexistentOrder() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.empty());

        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> orderService.getOrder(ORDER_ID));

        assertEquals("Order not found: 42", exception.getMessage());
        verify(orderRepository).findById(ORDER_ID);
    }

    @Test
    void cancelOrder_cancelsPendingOrderAndPersistsUpdatedStatus() {
        assertCancellationIsPersisted(OrderStatus.PENDING);
    }

    @Test
    void cancelOrder_cancelsConfirmedOrderAndPersistsUpdatedStatus() {
        assertCancellationIsPersisted(OrderStatus.CONFIRMED);
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {
        "PREPARING", "READY", "OUT_FOR_DELIVERY", "DELIVERED", "CANCELLED"
    })
    void cancelOrder_rejectsOrderThatIsNotCancellable(OrderStatus status) {
        Order existing = order(ORDER_ID, status);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(existing));

        IllegalOrderStateException exception = assertThrows(IllegalOrderStateException.class,
                () -> orderService.cancelOrder(ORDER_ID));

        assertEquals("Order cannot be cancelled in status " + status, exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void cancelOrder_rejectsUnknownOrderId() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.empty());

        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> orderService.cancelOrder(ORDER_ID));

        assertEquals("Order not found: 42", exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
    }

    private void assertCancellationIsPersisted(OrderStatus initialStatus) {
        Order existing = order(ORDER_ID, initialStatus);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(existing));
        when(orderRepository.save(existing)).thenReturn(existing);

        Order result = orderService.cancelOrder(ORDER_ID);

        assertSame(existing, result);
        assertEquals(OrderStatus.CANCELLED, result.getStatus());
        verify(orderRepository).save(existing);
    }

    private void stubCustomer(Role role) {
        when(userRepository.findById(CUSTOMER_ID))
                .thenReturn(Optional.of(new User("test-customer", "hash", "Test Customer", role)));
    }

    private void stubRestaurant(Restaurant restaurant) {
        restaurant.setId(RESTAURANT_ID);
        when(restaurantRepository.findById(RESTAURANT_ID)).thenReturn(Optional.of(restaurant));
    }

    private void stubMenuItem(MenuItem item) {
        when(menuItemRepository.findById(item.getId())).thenReturn(Optional.of(item));
    }

    private static Restaurant openRestaurant(double radiusKm, BigDecimal minimumOrderValue) {
        return new Restaurant("Test Restaurant", true, 32.0, 35.0,
                radiusKm, minimumOrderValue);
    }

    private static Restaurant closedRestaurant() {
        return new Restaurant("Closed Restaurant", false, 32.0, 35.0,
                5.0, BigDecimal.ZERO);
    }

    private static MenuItem menuItem(Long id, Long restaurantId, String name,
                                     String price, boolean available) {
        MenuItem item = new MenuItem(restaurantId, name, new BigDecimal(price), available);
        item.setId(id);
        return item;
    }

    private static OrderItemRequest request(Long menuItemId, int quantity) {
        return new OrderItemRequest(menuItemId, quantity);
    }

    private static Order order(Long id, OrderStatus status) {
        Order order = new Order(CUSTOMER_ID, RESTAURANT_ID,
                Collections.<OrderItem>emptyList(), NEARBY_ADDRESS);
        order.setId(id);
        order.setStatus(status);
        return order;
    }
}

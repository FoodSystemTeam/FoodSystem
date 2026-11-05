package com.kareem.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.exception.DeliveryPolicyException;
import com.kareem.fooddelivery.exception.InvalidOrderException;
import com.kareem.fooddelivery.exception.NotFoundException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.ExpressOrder;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderItem;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.OrderType;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.model.Role;
import com.kareem.fooddelivery.model.ScheduledOrder;
import com.kareem.fooddelivery.model.StandardOrder;
import com.kareem.fooddelivery.model.User;
import com.kareem.fooddelivery.repository.InMemoryMenuItemRepository;
import com.kareem.fooddelivery.repository.OrderRepository;
import com.kareem.fooddelivery.repository.RestaurantRepository;
import com.kareem.fooddelivery.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

class TypedOrderServiceTest {
    private static final Long CUSTOMER_ID = 11L;
    private static final Long RESTAURANT_ID = 22L;
    private static final Long ORDER_ID = 33L;
    private static final Long MENU_ITEM_ID = 44L;

    private UserRepository userRepository;
    private RestaurantRepository restaurantRepository;
    private OrderRepository orderRepository;
    private InMemoryMenuItemRepository menuItemRepository;
    private OrderService service;
    private User customer;
    private Restaurant restaurant;
    private MenuItem menuItem;
    private Address address;

    @BeforeEach
    void setUp() {
        userRepository = Mockito.mock(UserRepository.class);
        restaurantRepository = Mockito.mock(RestaurantRepository.class);
        orderRepository = Mockito.mock(OrderRepository.class);
        menuItemRepository = new InMemoryMenuItemRepository();
        service = new OrderService(userRepository, restaurantRepository, orderRepository,
                new OrderValidator(menuItemRepository));

        customer = new User("typed-customer", "hash", "Typed Customer", Role.CUSTOMER);
        customer.setId(CUSTOMER_ID);
        restaurant = restaurant(true, 5.0, BigDecimal.ZERO);
        restaurant.setId(RESTAURANT_ID);
        menuItem = new MenuItem(RESTAURANT_ID, "Meal", new BigDecimal("12.50"), true);
        menuItem.setId(MENU_ITEM_ID);
        menuItemRepository.save(menuItem);
        address = new Address("Restaurant St", "Test City", 32.0, 35.0);
    }

    @Test
    void legacyPlacementSignatureCreatesAndPersistsStandardOrder() {
        stubCustomer(customer);
        stubRestaurant(restaurant);
        stubSaveAssigningId();

        Order result = service.placeOrder(CUSTOMER_ID, RESTAURANT_ID,
                Collections.singletonList(request(1)), address);

        assertInstanceOf(StandardOrder.class, result);
        assertOrderProperties(result, OrderType.STANDARD);
        verifySavedOnce(result);
    }

    @Test
    void explicitStandardTypeCreatesAndPersistsStandardOrder() {
        stubCustomer(customer);
        stubRestaurant(restaurant);
        stubSaveAssigningId();

        Order result = service.placeOrder(OrderType.STANDARD, CUSTOMER_ID, RESTAURANT_ID,
                Collections.singletonList(request(1)), address, null);

        assertInstanceOf(StandardOrder.class, result);
        assertOrderProperties(result, OrderType.STANDARD);
        verifySavedOnce(result);
    }

    @Test
    void expressTypeCreatesPersistedExpressOrderWithSurchargeHook() {
        stubCustomer(customer);
        stubRestaurant(restaurant);
        stubSaveAssigningId();

        Order result = service.placeOrder(OrderType.EXPRESS, CUSTOMER_ID, RESTAURANT_ID,
                Collections.singletonList(request(1)), address, null);

        assertInstanceOf(ExpressOrder.class, result);
        assertOrderProperties(result, OrderType.EXPRESS);
        assertEquals(new BigDecimal("5.00"), result.getAdditionalDeliveryFee());
        verifySavedOnce(result);
    }

    @Test
    void futureScheduleCreatesPersistedScheduledOrderAndPreservesTimestamp() {
        LocalDateTime scheduledFor = LocalDateTime.now().plusHours(2);
        stubCustomer(customer);
        stubRestaurant(restaurant);
        stubSaveAssigningId();

        Order result = service.placeOrder(OrderType.SCHEDULED, CUSTOMER_ID, RESTAURANT_ID,
                Collections.singletonList(request(1)), address, scheduledFor);

        assertInstanceOf(ScheduledOrder.class, result);
        assertOrderProperties(result, OrderType.SCHEDULED);
        assertEquals(scheduledFor, ((ScheduledOrder) result).getScheduledFor());
        verifySavedOnce(result);
    }

    @Test
    void rejectsNullScheduleWithoutPersistingOrder() {
        stubCustomer(customer);
        stubRestaurant(restaurant);

        InvalidOrderException exception = assertThrows(InvalidOrderException.class,
                () -> service.placeOrder(OrderType.SCHEDULED, CUSTOMER_ID, RESTAURANT_ID,
                        Collections.singletonList(request(1)), address, null));

        assertEquals("Scheduled orders require a future delivery time", exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void rejectsPastScheduleWithoutPersistingOrder() {
        stubCustomer(customer);
        stubRestaurant(restaurant);

        InvalidOrderException exception = assertThrows(InvalidOrderException.class,
                () -> service.placeOrder(OrderType.SCHEDULED, CUSTOMER_ID, RESTAURANT_ID,
                        Collections.singletonList(request(1)), address, LocalDateTime.now().minusMinutes(1)));

        assertEquals("Scheduled orders require a future delivery time", exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void rejectsScheduleCapturedAtCurrentTimeWithoutPersistingOrder() {
        LocalDateTime validationBoundary = LocalDateTime.now();
        stubCustomer(customer);
        stubRestaurant(restaurant);

        InvalidOrderException exception = assertThrows(InvalidOrderException.class,
                () -> service.placeOrder(OrderType.SCHEDULED, CUSTOMER_ID, RESTAURANT_ID,
                        Collections.singletonList(request(1)), address, validationBoundary));

        assertEquals("Scheduled orders require a future delivery time", exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void rejectsNullOrderTypeAfterValidationWithoutPersistingOrder() {
        stubCustomer(customer);
        stubRestaurant(restaurant);

        InvalidOrderException exception = assertThrows(InvalidOrderException.class,
                () -> service.placeOrder(null, CUSTOMER_ID, RESTAURANT_ID,
                        Collections.singletonList(request(1)), address, null));

        assertEquals("Order type is required", exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void nonScheduledOrderTypesIgnorePastScheduleArgument() {
        stubCustomer(customer);
        stubRestaurant(restaurant);
        stubSaveAssigningId();
        LocalDateTime pastSchedule = LocalDateTime.now().minusDays(1);

        Order standard = service.placeOrder(OrderType.STANDARD, CUSTOMER_ID, RESTAURANT_ID,
                Collections.singletonList(request(1)), address, pastSchedule);
        Order express = service.placeOrder(OrderType.EXPRESS, CUSTOMER_ID, RESTAURANT_ID,
                Collections.singletonList(request(1)), address, pastSchedule);

        assertInstanceOf(StandardOrder.class, standard);
        assertInstanceOf(ExpressOrder.class, express);
        assertEquals(OrderType.STANDARD, standard.getType());
        assertEquals(OrderType.EXPRESS, express.getType());
        verify(orderRepository, times(2)).save(any(Order.class));
    }

    @Test
    void typedPlacementRejectsNonexistentCustomerWithoutFurtherLookupsOrSave() {
        when(userRepository.findById(CUSTOMER_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.placeOrder(OrderType.EXPRESS, CUSTOMER_ID,
                RESTAURANT_ID, Collections.singletonList(request(1)), address, null));

        verify(restaurantRepository, never()).findById(any());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void typedPlacementRejectsNonexistentRestaurantWithoutSaving() {
        stubCustomer(customer);
        when(restaurantRepository.findById(RESTAURANT_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.placeOrder(OrderType.EXPRESS, CUSTOMER_ID,
                RESTAURANT_ID, Collections.singletonList(request(1)), address, null));

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void typedPlacementRejectsNonCustomerRoleWithoutRestaurantLookupOrSave() {
        User manager = new User("manager", "hash", "Manager", Role.MANAGER);
        manager.setId(CUSTOMER_ID);
        stubCustomer(manager);

        InvalidOrderException exception = assertThrows(InvalidOrderException.class,
                () -> service.placeOrder(OrderType.SCHEDULED, CUSTOMER_ID, RESTAURANT_ID,
                        Collections.singletonList(request(1)), address, LocalDateTime.now().plusHours(1)));

        assertEquals("Only customers can place orders", exception.getMessage());
        verify(restaurantRepository, never()).findById(any());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void typedPlacementRejectsClosedRestaurantWithoutMenuLookupOrSave() {
        stubCustomer(customer);
        stubRestaurant(restaurant(false, 5.0, BigDecimal.ZERO));

        InvalidOrderException exception = assertThrows(InvalidOrderException.class,
                () -> service.placeOrder(OrderType.EXPRESS, CUSTOMER_ID, RESTAURANT_ID,
                        Collections.singletonList(request(1)), address, null));

        assertEquals("Restaurant is closed", exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void typedPlacementRejectsInvalidQuantityWithoutSaving() {
        stubCustomer(customer);
        stubRestaurant(restaurant);

        InvalidOrderException exception = assertThrows(InvalidOrderException.class,
                () -> service.placeOrder(OrderType.EXPRESS, CUSTOMER_ID, RESTAURANT_ID,
                        Collections.singletonList(request(0)), address, null));

        assertEquals("Quantity must be greater than zero", exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void typedPlacementRejectsUnavailableMenuItemWithoutSaving() {
        stubCustomer(customer);
        stubRestaurant(restaurant);
        MenuItem unavailable = new MenuItem(RESTAURANT_ID, "Unavailable", new BigDecimal("12.50"), false);
        unavailable.setId(99L);
        menuItemRepository.save(unavailable);

        assertThrows(InvalidOrderException.class, () -> service.placeOrder(OrderType.STANDARD,
                CUSTOMER_ID, RESTAURANT_ID, Collections.singletonList(new OrderItemRequest(99L, 1)),
                address, null));

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void typedPlacementRejectsAddressOutsideDeliveryZoneWithoutSaving() {
        stubCustomer(customer);
        stubRestaurant(restaurant(true, 1.0, BigDecimal.ZERO));
        Address farAddress = new Address("Far St", "Test City", 33.0, 35.0);

        DeliveryPolicyException exception = assertThrows(DeliveryPolicyException.class,
                () -> service.placeOrder(OrderType.EXPRESS, CUSTOMER_ID, RESTAURANT_ID,
                        Collections.singletonList(request(1)), farAddress, null));

        assertEquals("Address is outside the delivery zone", exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void typedPlacementRejectsOrderBelowMinimumWithoutSaving() {
        stubCustomer(customer);
        stubRestaurant(restaurant(true, 5.0, new BigDecimal("20.00")));

        DeliveryPolicyException exception = assertThrows(DeliveryPolicyException.class,
                () -> service.placeOrder(OrderType.STANDARD, CUSTOMER_ID, RESTAURANT_ID,
                        Collections.singletonList(request(1)), address, null));

        assertEquals("Order is below the minimum order value of 20.00", exception.getMessage());
        verify(orderRepository, never()).save(any(Order.class));
    }

    private void assertOrderProperties(Order order, OrderType expectedType) {
        assertEquals(expectedType, order.getType());
        assertEquals(CUSTOMER_ID, order.getCustomerId());
        assertEquals(RESTAURANT_ID, order.getRestaurantId());
        assertEquals(address, order.getDeliveryAddress());
        assertEquals(OrderStatus.PENDING, order.getStatus());
        assertEquals(1, order.getItems().size());
        OrderItem item = order.getItems().get(0);
        assertEquals(MENU_ITEM_ID, item.getMenuItemId());
        assertEquals("Meal", item.getName());
        assertEquals(new BigDecimal("12.50"), item.getUnitPrice());
        assertEquals(1, item.getQuantity());
        assertEquals(new BigDecimal("12.50"), order.getTotal());
    }

    private void verifySavedOnce(Order expected) {
        ArgumentCaptor<Order> savedOrder = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository, times(1)).save(savedOrder.capture());
        assertSame(expected, savedOrder.getValue());
        assertEquals(ORDER_ID, expected.getId());
    }

    private void stubCustomer(User user) {
        when(userRepository.findById(CUSTOMER_ID)).thenReturn(Optional.of(user));
    }

    private void stubRestaurant(Restaurant value) {
        when(restaurantRepository.findById(RESTAURANT_ID)).thenReturn(Optional.of(value));
    }

    private void stubSaveAssigningId() {
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order saved = invocation.getArgument(0);
            saved.setId(ORDER_ID);
            return saved;
        });
    }

    private static Restaurant restaurant(boolean open, double radiusKm, BigDecimal minimum) {
        Restaurant value = new Restaurant("Typed Test Restaurant", open, 32.0, 35.0, radiusKm, minimum);
        value.setId(RESTAURANT_ID);
        return value;
    }

    private static OrderItemRequest request(int quantity) {
        return new OrderItemRequest(MENU_ITEM_ID, quantity);
    }
}

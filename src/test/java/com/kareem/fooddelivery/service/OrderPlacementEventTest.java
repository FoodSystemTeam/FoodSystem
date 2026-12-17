package com.kareem.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.factory.OrderFactory;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.OrderType;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.model.Role;
import com.kareem.fooddelivery.model.User;
import com.kareem.fooddelivery.notification.OrderEvent;
import com.kareem.fooddelivery.notification.OrderEventPublisher;
import com.kareem.fooddelivery.notification.OrderEventType;
import com.kareem.fooddelivery.repository.MenuItemRepository;
import com.kareem.fooddelivery.repository.OrderRepository;
import com.kareem.fooddelivery.repository.RestaurantRepository;
import com.kareem.fooddelivery.repository.UserRepository;
import com.kareem.fooddelivery.util.TimeProvider;
import java.math.BigDecimal;
import java.time.LocalDateTime;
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
class OrderPlacementEventTest {
    private static final Long CUSTOMER_ID = 11L;
    private static final Long RESTAURANT_ID = 22L;
    private static final Long MENU_ITEM_ID = 33L;
    private static final Long ORDER_ID = 44L;

    @Mock
    private UserRepository userRepository;
    @Mock
    private RestaurantRepository restaurantRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private MenuItemRepository menuItemRepository;
    @Mock
    private OrderStatusService statusService;
    @Mock
    private OrderEventPublisher eventPublisher;
    @Mock
    private TimeProvider timeProvider;

    private Address address;
    private User customer;
    private Restaurant restaurant;
    private MenuItem menuItem;
    private OrderValidator validator;

    @BeforeEach
    void setUp() {
        address = new Address("Main St", "Test City", 32.0, 35.0);
        customer = new User("customer", "hash", "Customer", Role.CUSTOMER);
        customer.setId(CUSTOMER_ID);
        restaurant = new Restaurant("Test Restaurant", true, 32.0, 35.0,
                5.0, BigDecimal.ZERO);
        restaurant.setId(RESTAURANT_ID);
        menuItem = new MenuItem(RESTAURANT_ID, "Meal", new BigDecimal("12.50"), true);
        menuItem.setId(MENU_ITEM_ID);
        validator = new OrderValidator(menuItemRepository);
    }

    @Test
    void sharedPublisherPlacementPublishesOneOrderPlacedEventForSavedOrder() {
        stubValidPlacement();
        OrderService service = sharedPublisherService();

        Order result = service.placeOrder(
                OrderType.STANDARD,
                CUSTOMER_ID,
                RESTAURANT_ID,
                Collections.singletonList(new OrderItemRequest(MENU_ITEM_ID, 1)),
                address,
                null);

        assertEquals(ORDER_ID, result.getId());
        assertEquals(OrderStatus.PENDING, result.getStatus());
        ArgumentCaptor<OrderEvent> eventCaptor = ArgumentCaptor.forClass(OrderEvent.class);
        verify(eventPublisher, times(1)).notifyObservers(eventCaptor.capture());

        OrderEvent event = eventCaptor.getValue();
        assertSame(result, event.getOrder());
        assertEquals(OrderEventType.ORDER_PLACED, event.getType());
        assertEquals(null, event.getPreviousStatus());
        assertEquals(OrderStatus.PENDING, event.getNewStatus());
        assertEquals(null, event.getDriver());
        assertSame(restaurant, event.getRestaurant());
    }

    @Test
    void orderPlacementPublishesEventAfterSuccessfulPersistence() {
        stubValidPlacement();
        OrderService service = sharedPublisherService();

        service.placeOrder(
                OrderType.STANDARD,
                CUSTOMER_ID,
                RESTAURANT_ID,
                Collections.singletonList(new OrderItemRequest(MENU_ITEM_ID, 1)),
                address,
                null);

        InOrder inOrder = inOrder(orderRepository, eventPublisher);
        inOrder.verify(orderRepository).save(any(Order.class));
        inOrder.verify(eventPublisher).notifyObservers(any(OrderEvent.class));
    }

    @Test
    void persistenceFailurePublishesNoOrderPlacedEvent() {
        stubValidLookups();
        when(orderRepository.save(any(Order.class)))
                .thenThrow(new IllegalStateException("order store unavailable"));
        OrderService service = sharedPublisherService();

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> service.placeOrder(
                        OrderType.STANDARD,
                        CUSTOMER_ID,
                        RESTAURANT_ID,
                        Collections.singletonList(new OrderItemRequest(MENU_ITEM_ID, 1)),
                        address,
                        null));

        assertEquals("order store unavailable", exception.getMessage());
        verify(eventPublisher, never()).notifyObservers(any(OrderEvent.class));
    }

    @Test
    void legacyFourArgumentConstructorStillPlacesAndPersistsStandardOrder() {
        stubValidPlacement();
        OrderService service = new OrderService(
                userRepository,
                restaurantRepository,
                orderRepository,
                validator);

        Order result = service.placeOrder(
                CUSTOMER_ID,
                RESTAURANT_ID,
                Collections.singletonList(new OrderItemRequest(MENU_ITEM_ID, 1)),
                address);

        assertEquals(ORDER_ID, result.getId());
        assertEquals(OrderStatus.PENDING, result.getStatus());
        assertEquals(OrderType.STANDARD, result.getType());
        verify(orderRepository, times(1)).save(any(Order.class));
    }

    @Test
    void legacyFiveArgumentConstructorStillPlacesAndPersistsStandardOrder() {
        stubValidPlacement();
        OrderService service = new OrderService(
                userRepository,
                restaurantRepository,
                orderRepository,
                validator,
                statusService);

        Order result = service.placeOrder(
                CUSTOMER_ID,
                RESTAURANT_ID,
                Collections.singletonList(new OrderItemRequest(MENU_ITEM_ID, 1)),
                address);

        assertEquals(ORDER_ID, result.getId());
        assertEquals(OrderStatus.PENDING, result.getStatus());
        assertEquals(OrderType.STANDARD, result.getType());
        verify(orderRepository, times(1)).save(any(Order.class));
    }

    @Test
    void sharedPublisherConstructorRejectsNullPublisher() {
        assertThrows(NullPointerException.class,
                () -> new OrderService(
                        userRepository,
                        restaurantRepository,
                        orderRepository,
                        validator,
                        statusService,
                        new OrderFactory(),
                        null,
                        timeProvider));
    }

    @Test
    void sharedPublisherConstructorRejectsNullTimeProvider() {
        assertThrows(NullPointerException.class,
                () -> new OrderService(
                        userRepository,
                        restaurantRepository,
                        orderRepository,
                        validator,
                        statusService,
                        new OrderFactory(),
                        eventPublisher,
                        null));
    }

    private OrderService sharedPublisherService() {
        return new OrderService(
                userRepository,
                restaurantRepository,
                orderRepository,
                validator,
                statusService,
                new OrderFactory(),
                eventPublisher,
                timeProvider);
    }

    private void stubValidPlacement() {
        stubValidLookups();
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setId(ORDER_ID);
            return order;
        });
    }

    private void stubValidLookups() {
        when(userRepository.findById(CUSTOMER_ID)).thenReturn(Optional.of(customer));
        when(restaurantRepository.findById(RESTAURANT_ID)).thenReturn(Optional.of(restaurant));
        when(menuItemRepository.findById(MENU_ITEM_ID)).thenReturn(Optional.of(menuItem));
    }
}

package com.kareem.fooddelivery.ui;

import com.kareem.fooddelivery.notification.OrderEventPublisher;
import com.kareem.fooddelivery.util.SystemTimeProvider;
import com.kareem.fooddelivery.config.DataSeeder;
import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.User;
import java.util.ArrayList;
import java.util.List;
import com.kareem.fooddelivery.notification.ConsoleNotificationService;
import com.kareem.fooddelivery.notification.NotificationService;
import com.kareem.fooddelivery.repository.DriverRepository;
import com.kareem.fooddelivery.repository.InMemoryDriverRepository;
import com.kareem.fooddelivery.repository.InMemoryMenuItemRepository;
import com.kareem.fooddelivery.repository.InMemoryOrderRepository;
import com.kareem.fooddelivery.repository.InMemoryPaymentRepository;
import com.kareem.fooddelivery.repository.InMemoryRestaurantRepository;
import com.kareem.fooddelivery.repository.InMemoryUserRepository;
import com.kareem.fooddelivery.repository.MenuItemRepository;
import com.kareem.fooddelivery.repository.OrderRepository;
import com.kareem.fooddelivery.repository.PaymentRepository;
import com.kareem.fooddelivery.repository.RestaurantRepository;
import com.kareem.fooddelivery.repository.UserRepository;
import com.kareem.fooddelivery.service.AuthService;
import com.kareem.fooddelivery.service.BillingService;
import com.kareem.fooddelivery.service.DeliveryAssignmentService;
import com.kareem.fooddelivery.service.DeliveryFeeCalculator;
import com.kareem.fooddelivery.service.MenuService;
import com.kareem.fooddelivery.service.OrderService;
import com.kareem.fooddelivery.service.OrderStatusService;
import com.kareem.fooddelivery.service.OrderValidator;
import com.kareem.fooddelivery.service.PaymentService;
import com.kareem.fooddelivery.service.RestaurantService;

public final class AppContext {
    public static final AppContext INSTANCE = new AppContext();

    public final UserRepository users = new InMemoryUserRepository();
    public final RestaurantRepository restaurants = new InMemoryRestaurantRepository();
    public final MenuItemRepository menu = new InMemoryMenuItemRepository();
    public final OrderRepository orders = new InMemoryOrderRepository();
    public final DriverRepository drivers = new InMemoryDriverRepository();
    public final PaymentRepository payments = new InMemoryPaymentRepository();

    public final NotificationService notifier = new ConsoleNotificationService();

    public final AuthService auth;
    public final RestaurantService restaurantService;
    public final MenuService menuService;
    public final OrderValidator orderValidator;
    public final OrderStatusService statusService;
    public final OrderService orderService;
    public final BillingService billing;
    public final DeliveryAssignmentService assignment;
    public final PaymentService paymentService;
    public final OrderEventPublisher eventPublisher;

    public User currentUser;

    public final List<OrderItemRequest> basket = new ArrayList<>();
    public final CheckoutSession checkoutSession = new CheckoutSession();
    public Long selectedRestaurantId;

    public void clearSession() {
        currentUser = null;
        basket.clear();
        checkoutSession.clear();
        selectedRestaurantId = null;
        currentOrderId = null;
        deliveryAddress = null;
        deliveryContactNumber = null;
    }

    public void logout() {
        clearSession();
    }
    public Long currentOrderId;
    public Address deliveryAddress = null;
    public String deliveryContactNumber = null;

    private AppContext() {
        DataSeeder.seed(users, restaurants, menu);
        DataSeeder.seedDrivers(drivers);

        auth = new AuthService(users);
        restaurantService = new RestaurantService(restaurants);
        menuService = new MenuService(menu, restaurants);
        orderValidator = new OrderValidator(menu);
        eventPublisher = new OrderEventPublisher(notifier, restaurants);
        statusService = new OrderStatusService(orders, drivers, eventPublisher);
        orderService = new OrderService(users, restaurants, orders, orderValidator, statusService, eventPublisher, new SystemTimeProvider());
        billing = new BillingService(orders, restaurants, new DeliveryFeeCalculator());
        assignment = new DeliveryAssignmentService(orders, restaurants, drivers, eventPublisher);
        paymentService = new PaymentService(orders, payments);
    }
}
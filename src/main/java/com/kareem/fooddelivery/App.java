package com.kareem.fooddelivery;

import com.kareem.fooddelivery.config.DataSeeder;
import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.BicycleDriver;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderType;
import com.kareem.fooddelivery.notification.ConsoleNotificationService;
import com.kareem.fooddelivery.notification.NotificationService;
import com.kareem.fooddelivery.notification.OrderEventPublisher;
import com.kareem.fooddelivery.repository.*;
import com.kareem.fooddelivery.service.*;
import com.kareem.fooddelivery.strategy.driver.NearestDriverStrategy;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/** Manual smoke test (Sprints 1-5). Run as Java Application. */
public class App {
    public static void main(String[] args) {
        UserRepository users = new InMemoryUserRepository();
        RestaurantRepository restaurants = new InMemoryRestaurantRepository();
        MenuItemRepository menu = new InMemoryMenuItemRepository();
        OrderRepository orders = new InMemoryOrderRepository();
        DriverRepository drivers = new InMemoryDriverRepository();
        NotificationService notifier = new ConsoleNotificationService();
        OrderEventPublisher eventPublisher = new OrderEventPublisher(notifier, restaurants);
        DataSeeder.seed(users, restaurants, menu);
        DataSeeder.seedDrivers(drivers);

        AuthService auth = new AuthService(users);
        OrderStatusService statusService = new OrderStatusService(orders, drivers, eventPublisher);
        OrderService orderService = new OrderService(users, restaurants, orders, new OrderValidator(menu),
                statusService, eventPublisher);
        BillingService billing = new BillingService(orders, restaurants, new DeliveryFeeCalculator());
        DeliveryAssignmentService assignment = new DeliveryAssignmentService(orders, restaurants, drivers,
                eventPublisher);

        Long customerId = auth.login("customer1", "pass123").getId();
        Address nearby = new Address("Rafidia St", "Nablus", 32.2230, 35.2560);
        List<OrderItemRequest> basket = Arrays.asList(new OrderItemRequest(1L, 2), new OrderItemRequest(2L, 1));

        // --- order types (US5.1 / US5.2)
        Order standard = orderService.placeOrder(customerId, 1L, basket, nearby);
        Order express = orderService.placeOrder(OrderType.EXPRESS, customerId, 1L, basket, nearby, null);
        Order scheduled = orderService.placeOrder(OrderType.SCHEDULED, customerId, 1L, basket, nearby,
                LocalDateTime.now().plusHours(2));
        run("scheduled in the past", () -> orderService.placeOrder(OrderType.SCHEDULED, customerId, 1L, basket,
                nearby, LocalDateTime.now().minusHours(1)));
        for (Order o : Arrays.asList(standard, express, scheduled)) {
            System.out.println(o.getClass().getSimpleName() + " (" + o.getType() + ") total with fee = "
                    + billing.calculateBill(o.getId()).getFinalTotal());
        }

        // --- driver types (US5.3 / US5.4)
        BicycleDriver bike = new BicycleDriver("Test", 0, 0);
        System.out.println("Bicycle 6 km trip allowed? " + bike.canDeliver(6.0, 1));
        System.out.println("Bicycle 3 km, 2 items allowed? " + bike.canDeliver(3.0, 2));

        Order big = orderService.placeOrder(customerId, 1L, Arrays.asList(new OrderItemRequest(1L, 8)), nearby);
        assignment.assignDriver(big.getId(), new NearestDriverStrategy());
        String type = drivers.findById(big.getDriverId()).get().getClass().getSimpleName();
        System.out.println("8-item order (bicycle excluded) -> " + type);
    }

    private static void run(String label, Runnable r) {
        try {
            r.run();
            System.out.println(label + " -> NOT REJECTED (bug)");
        } catch (RuntimeException e) {
            System.out.println(label + " -> " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
}

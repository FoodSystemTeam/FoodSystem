package com.kareem.fooddelivery;

import com.kareem.fooddelivery.config.DataSeeder;
import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.notification.ConsoleNotificationService;
import com.kareem.fooddelivery.notification.NotificationService;
import com.kareem.fooddelivery.repository.*;
import com.kareem.fooddelivery.service.*;
import com.kareem.fooddelivery.strategy.driver.FastestDriverStrategy;
import com.kareem.fooddelivery.strategy.driver.NearestDriverStrategy;
import java.util.Arrays;
import java.util.List;

/** Manual smoke test (Sprints 1-3). Run as Java Application. */
public class App {
    public static void main(String[] args) {
        UserRepository users = new InMemoryUserRepository();
        RestaurantRepository restaurants = new InMemoryRestaurantRepository();
        MenuItemRepository menu = new InMemoryMenuItemRepository();
        OrderRepository orders = new InMemoryOrderRepository();
        DriverRepository drivers = new InMemoryDriverRepository();
        NotificationService notifier = new ConsoleNotificationService();
        DataSeeder.seed(users, restaurants, menu);
        DataSeeder.seedDrivers(drivers);

        AuthService auth = new AuthService(users);
        OrderStatusService statusService = new OrderStatusService(orders, drivers, notifier);
        OrderService orderService = new OrderService(users, restaurants, orders, new OrderValidator(menu), statusService);
        DeliveryAssignmentService assignment = new DeliveryAssignmentService(orders, restaurants, drivers, notifier);

        Long customerId = auth.login("customer1", "pass123").getId();
        Address nearby = new Address("Rafidia St", "Nablus", 32.2230, 35.2560);
        List<OrderItemRequest> basket = Arrays.asList(new OrderItemRequest(1L, 2), new OrderItemRequest(2L, 1));

        Order o1 = orderService.placeOrder(customerId, 1L, basket, nearby);
        Order o2 = orderService.placeOrder(customerId, 1L, basket, nearby);
        Order o3 = orderService.placeOrder(customerId, 1L, basket, nearby);

        assignment.assignDriver(o1.getId(), new FastestDriverStrategy());
        System.out.println("Fastest -> " + driverName(drivers, o1));
        assignment.assignDriver(o2.getId(), new NearestDriverStrategy());
        System.out.println("Nearest (Layla busy now) -> " + driverName(drivers, o2));
        run("no driver left", () -> assignment.assignDriver(o3.getId(), new NearestDriverStrategy()));
        run("busy driver (manual)", () -> assignment.assignDriver(o3.getId(), 3L));

        statusService.updateStatus(o1.getId(), OrderStatus.CONFIRMED);
        statusService.updateStatus(o1.getId(), OrderStatus.OUT_FOR_DELIVERY);
        statusService.updateStatus(o1.getId(), OrderStatus.DELIVERED);
        System.out.println("Layla after delivery -> " + drivers.findById(2L).get().getStatus());
    }

    private static String driverName(DriverRepository drivers, Order o) {
        return drivers.findById(o.getDriverId()).get().getName();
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

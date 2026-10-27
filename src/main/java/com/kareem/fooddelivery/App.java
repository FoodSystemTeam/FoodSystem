package com.kareem.fooddelivery;

import com.kareem.fooddelivery.config.DataSeeder;
import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.repository.*;
import com.kareem.fooddelivery.service.*;
import java.util.Arrays;
import java.util.Collections;

/** Manual smoke test (Sprints 1-2). Run as Java Application. */
public class App {
    public static void main(String[] args) {
        UserRepository users = new InMemoryUserRepository();
        RestaurantRepository restaurants = new InMemoryRestaurantRepository();
        MenuItemRepository menu = new InMemoryMenuItemRepository();
        OrderRepository orders = new InMemoryOrderRepository();
        DataSeeder.seed(users, restaurants, menu);

        AuthService auth = new AuthService(users);
        OrderService orderService = new OrderService(users, restaurants, orders, new OrderValidator(menu));

        Long customerId = auth.login("customer1", "pass123").getId();
        Address nearby = new Address("Rafidia St", "Nablus", 32.2230, 35.2560);
        Address faraway = new Address("Ramallah Rd", "Ramallah", 31.9038, 35.2034);

        Order o = orderService.placeOrder(customerId, 1L,
                Arrays.asList(new OrderItemRequest(1L, 2), new OrderItemRequest(2L, 1)), nearby);
        System.out.println("Order #" + o.getId() + " " + o.getStatus() + " total=" + o.getTotal());

        run("empty order", () -> orderService.placeOrder(customerId, 1L, Collections.<OrderItemRequest>emptyList(), nearby));
        run("bad quantity", () -> orderService.placeOrder(customerId, 1L, Arrays.asList(new OrderItemRequest(1L, 0)), nearby));
        run("unavailable item", () -> orderService.placeOrder(customerId, 1L, Arrays.asList(new OrderItemRequest(3L, 1)), nearby));
        run("outside zone", () -> orderService.placeOrder(customerId, 1L, Arrays.asList(new OrderItemRequest(1L, 2)), faraway));
        run("below minimum", () -> orderService.placeOrder(customerId, 1L, Arrays.asList(new OrderItemRequest(2L, 1)), nearby));

        System.out.println("Cancelled -> " + orderService.cancelOrder(o.getId()).getStatus());

        Order o2 = orderService.placeOrder(customerId, 1L, Arrays.asList(new OrderItemRequest(1L, 2)), nearby);
        o2.setStatus(OrderStatus.PREPARING);
        run("cancel while preparing", () -> orderService.cancelOrder(o2.getId()));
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

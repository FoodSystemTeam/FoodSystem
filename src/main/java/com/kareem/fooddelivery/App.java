package com.kareem.fooddelivery;

import com.kareem.fooddelivery.config.DataSeeder;
import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Bill;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.notification.ConsoleNotificationService;
import com.kareem.fooddelivery.notification.NotificationService;
import com.kareem.fooddelivery.repository.*;
import com.kareem.fooddelivery.service.*;
import com.kareem.fooddelivery.strategy.pricing.*;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

/** Manual smoke test (Sprints 1-4). Run as Java Application. */
public class App {
    public static void main(String[] args) {
        UserRepository users = new InMemoryUserRepository();
        RestaurantRepository restaurants = new InMemoryRestaurantRepository();
        MenuItemRepository menu = new InMemoryMenuItemRepository();
        OrderRepository orders = new InMemoryOrderRepository();
        DriverRepository drivers = new InMemoryDriverRepository();
        PaymentRepository payments = new InMemoryPaymentRepository();
        NotificationService notifier = new ConsoleNotificationService();
        DataSeeder.seed(users, restaurants, menu);
        DataSeeder.seedDrivers(drivers);

        AuthService auth = new AuthService(users);
        OrderStatusService statusService = new OrderStatusService(orders, drivers, notifier);
        OrderService orderService = new OrderService(users, restaurants, orders, new OrderValidator(menu), statusService);
        BillingService billing = new BillingService(orders, restaurants, new DeliveryFeeCalculator());
        PaymentService paymentService = new PaymentService(orders, payments);

        Long customerId = auth.login("customer1", "pass123").getId();
        Address nearby = new Address("Rafidia St", "Nablus", 32.2230, 35.2560);
        List<OrderItemRequest> basket = Arrays.asList(new OrderItemRequest(1L, 2), new OrderItemRequest(2L, 1));
        Order o = orderService.placeOrder(customerId, 1L, basket, nearby);

        print("normal", billing.calculateBill(o.getId()));
        print("peak", billing.calculateBill(o.getId(), new PeakHourPricingStrategy()));
        print("express", billing.calculateBill(o.getId(), new ExpressPricingStrategy()));
        print("promo", billing.calculateBill(o.getId(), new PromotionalPricingStrategy(10)));

        run("PENDING -> READY", () -> statusService.updateStatus(o.getId(), OrderStatus.READY));
        statusService.updateStatus(o.getId(), OrderStatus.CONFIRMED);
        statusService.updateStatus(o.getId(), OrderStatus.PREPARING);
        statusService.updateStatus(o.getId(), OrderStatus.READY);
        statusService.updateStatus(o.getId(), OrderStatus.OUT_FOR_DELIVERY);
        statusService.updateStatus(o.getId(), OrderStatus.DELIVERED);
        run("modify delivered", () -> statusService.updateStatus(o.getId(), OrderStatus.CANCELLED));
        run("bill delivered", () -> billing.calculateBill(o.getId()));

        run("cash too low", () -> paymentService.payCash(o.getId(), new BigDecimal("5.00")));
        System.out.println("Paid with 40.00 -> " + paymentService.payCash(o.getId(), new BigDecimal("40.00")).getStatus());
        run("pay twice", () -> paymentService.payCash(o.getId(), new BigDecimal("40.00")));
        System.out.println("Payment records: " + paymentService.getPayments(o.getId()).size());
    }

    private static void print(String label, Bill b) {
        System.out.println(label + ": items=" + b.getItemsTotal() + " fee=" + b.getDeliveryFee()
                + " discount=" + b.getDiscount() + " total=" + b.getFinalTotal());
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

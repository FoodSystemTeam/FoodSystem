package com.kareem.fooddelivery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.exception.InvalidOrderException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Bill;
import com.kareem.fooddelivery.model.BicycleDriver;
import com.kareem.fooddelivery.model.Driver;
import com.kareem.fooddelivery.model.DriverStatus;
import com.kareem.fooddelivery.model.ExpressOrder;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderItem;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.OrderType;
import com.kareem.fooddelivery.model.Payment;
import com.kareem.fooddelivery.model.PaymentMethod;
import com.kareem.fooddelivery.model.PaymentStatus;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.model.Role;
import com.kareem.fooddelivery.model.ScheduledOrder;
import com.kareem.fooddelivery.model.StandardOrder;
import com.kareem.fooddelivery.model.User;
import com.kareem.fooddelivery.notification.NotificationService;
import com.kareem.fooddelivery.repository.InMemoryDriverRepository;
import com.kareem.fooddelivery.repository.InMemoryMenuItemRepository;
import com.kareem.fooddelivery.repository.InMemoryOrderRepository;
import com.kareem.fooddelivery.repository.InMemoryPaymentRepository;
import com.kareem.fooddelivery.repository.InMemoryRestaurantRepository;
import com.kareem.fooddelivery.repository.InMemoryUserRepository;
import com.kareem.fooddelivery.service.BillingService;
import com.kareem.fooddelivery.service.DeliveryAssignmentService;
import com.kareem.fooddelivery.service.DeliveryFeeCalculator;
import com.kareem.fooddelivery.service.OrderService;
import com.kareem.fooddelivery.service.OrderStatusService;
import com.kareem.fooddelivery.service.OrderValidator;
import com.kareem.fooddelivery.service.PaymentService;
import com.kareem.fooddelivery.strategy.driver.NearestDriverStrategy;
import com.kareem.fooddelivery.strategy.pricing.ExpressPricingStrategy;
import com.kareem.fooddelivery.strategy.pricing.NormalPricingStrategy;
import com.kareem.fooddelivery.util.DistanceCalculator;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class Sprint5CrossFeatureIntegrationTest {
    @Test
    void standardOrderCompletesBillingPaymentAssignmentAndDeliveryLifecycle() {
        Fixture fixture = new Fixture();
        Order order = fixture.placeOrder(OrderType.STANDARD, 2, null);

        assertInstanceOf(StandardOrder.class, order);
        assertEquals(OrderStatus.PENDING, order.getStatus());
        assertSame(order, fixture.orderRepository.findById(order.getId()).orElse(null));

        Bill bill = fixture.billingService.calculateBill(order.getId(), new NormalPricingStrategy());

        assertEquals(new BigDecimal("20.00"), bill.getItemsTotal());
        assertEquals(new BigDecimal("3.11"), bill.getDeliveryFee());
        assertEquals(new BigDecimal("0.00"), bill.getDiscount());
        assertEquals(new BigDecimal("23.11"), bill.getFinalTotal());
        assertEquals("NORMAL", bill.getPricingStrategy());
        assertSame(bill, fixture.persistedOrder(order.getId()).getBill());

        Payment payment = fixture.paymentService.payCash(order.getId(), bill.getFinalTotal());

        assertPayment(payment, order.getId(), new BigDecimal("23.11"));
        assertSame(payment, fixture.paymentRepository.findById(payment.getId()).orElse(null));
        assertTrue(fixture.paymentService.isPaid(order.getId()));
        assertEquals(Collections.singletonList(payment), fixture.paymentService.getPayments(order.getId()));

        BicycleDriver bicycle = fixture.addDriver(new BicycleDriver("Standard Bicycle", 0.001, 0.0));
        double routeKm = fixture.routeKm(bicycle, order);
        assertTrue(routeKm <= BicycleDriver.MAX_TRIP_KM);
        assertTrue(bicycle.canDeliver(routeKm, order.getTotalQuantity()));
        fixture.assignmentService.assignDriver(order.getId(), new NearestDriverStrategy());

        assertEquals(bicycle.getId(), fixture.persistedOrder(order.getId()).getDriverId());
        assertEquals(DriverStatus.BUSY,
                fixture.driverRepository.findById(bicycle.getId()).orElse(null).getStatus());

        for (OrderStatus status : Arrays.asList(
                OrderStatus.CONFIRMED,
                OrderStatus.PREPARING,
                OrderStatus.READY,
                OrderStatus.OUT_FOR_DELIVERY,
                OrderStatus.DELIVERED)) {
            fixture.orderStatusService.updateStatus(order.getId(), status);
        }

        Order delivered = fixture.persistedOrder(order.getId());
        Driver releasedDriver = fixture.driverRepository.findById(bicycle.getId())
                .orElseThrow(() -> new AssertionError("Driver record was not retained"));
        assertEquals(OrderStatus.DELIVERED, delivered.getStatus());
        assertEquals(bicycle.getId(), delivered.getDriverId());
        assertEquals(DriverStatus.AVAILABLE, releasedDriver.getStatus());
        assertEquals(Arrays.asList(
                "Driver Standard Bicycle has been assigned to order #1",
                "Order #1 status changed to CONFIRMED",
                "Order #1 status changed to PREPARING",
                "Order #1 status changed to READY",
                "Order #1 is out for delivery",
                "Order #1 has been delivered"), fixture.notifications.messages());
        assertEquals(Collections.nCopies(6, fixture.customer.getId()), fixture.notifications.userIds());
    }

    @Test
    void expressOrderSurchargeDiffersFromStandardAndPaymentAndVehicleEligibilityWork() {
        Fixture fixture = new Fixture();
        Order standard = fixture.placeOrder(OrderType.STANDARD, 6, null);
        Order express = fixture.placeOrder(OrderType.EXPRESS, 6, null);

        assertInstanceOf(StandardOrder.class, standard);
        assertInstanceOf(ExpressOrder.class, express);
        Bill standardBill = fixture.billingService.calculateBill(standard.getId());
        Bill expressBill = fixture.billingService.calculateBill(express.getId(), new NormalPricingStrategy());

        assertEquals(new BigDecimal("60.00"), standardBill.getItemsTotal());
        assertEquals(new BigDecimal("3.11"), standardBill.getDeliveryFee());
        assertEquals(new BigDecimal("63.11"), standardBill.getFinalTotal());
        assertEquals(new BigDecimal("60.00"), expressBill.getItemsTotal());
        assertEquals(new BigDecimal("8.11"), expressBill.getDeliveryFee());
        assertEquals(new BigDecimal("68.11"), expressBill.getFinalTotal());
        assertEquals(new BigDecimal("5.00"),
                expressBill.getFinalTotal().subtract(standardBill.getFinalTotal()));

        Payment payment = fixture.paymentService.payCash(express.getId(), expressBill.getFinalTotal());
        assertPayment(payment, express.getId(), new BigDecimal("68.11"));
        assertTrue(fixture.paymentService.isPaid(express.getId()));

        BicycleDriver closeButOverCapacity = fixture.addDriver(
                new BicycleDriver("Too Small Bicycle", 0.001, 0.0));
        com.kareem.fooddelivery.model.MotorcycleDriver motorcycle = fixture.addDriver(
                new com.kareem.fooddelivery.model.MotorcycleDriver("Eligible Motorcycle", 0.02, 0.0));
        double bicycleRouteKm = fixture.routeKm(closeButOverCapacity, express);
        double motorcycleRouteKm = fixture.routeKm(motorcycle, express);
        assertTrue(bicycleRouteKm < BicycleDriver.MAX_TRIP_KM);
        assertFalse(closeButOverCapacity.canDeliver(bicycleRouteKm, express.getTotalQuantity()));
        assertTrue(motorcycle.canDeliver(motorcycleRouteKm, express.getTotalQuantity()));

        fixture.assignmentService.assignDriver(express.getId(), new NearestDriverStrategy());

        assertEquals(motorcycle.getId(), fixture.persistedOrder(express.getId()).getDriverId());
        assertEquals(DriverStatus.BUSY, fixture.driverRepository.findById(motorcycle.getId())
                .orElseThrow(() -> new AssertionError("Motorcycle record was not retained")).getStatus());
        assertEquals(Collections.singletonList(payment),
                fixture.paymentService.getPayments(express.getId()));
    }

    @Test
    void expressPricingMultipliesTheBaseFeePlusExpressSurcharge() {
        Fixture fixture = new Fixture();
        Order express = fixture.placeOrder(OrderType.EXPRESS, 2, null);

        Bill normalBill = fixture.billingService.calculateBill(express.getId(), new NormalPricingStrategy());
        Bill expressPricedBill = fixture.billingService.calculateBill(
                express.getId(), new ExpressPricingStrategy());

        assertEquals(new BigDecimal("8.11"), normalBill.getDeliveryFee());
        assertEquals(new BigDecimal("16.22"), expressPricedBill.getDeliveryFee());
        assertEquals(new BigDecimal("36.22"), expressPricedBill.getFinalTotal());
        assertEquals("EXPRESS", expressPricedBill.getPricingStrategy());
        assertSame(expressPricedBill, fixture.persistedOrder(express.getId()).getBill());
    }

    @Test
    void scheduledOrderRetainsItsScheduleAndPendingStateAfterBillCalculation() {
        Fixture fixture = new Fixture();
        LocalDateTime scheduledFor = LocalDateTime.now().plusDays(1);
        Order order = fixture.placeOrder(OrderType.SCHEDULED, 2, scheduledFor);

        assertInstanceOf(ScheduledOrder.class, order);
        assertEquals(scheduledFor, ((ScheduledOrder) order).getScheduledFor());
        assertEquals(OrderStatus.PENDING, order.getStatus());

        Bill bill = fixture.billingService.calculateBill(order.getId());

        assertEquals(new BigDecimal("20.00"), bill.getItemsTotal());
        assertEquals(new BigDecimal("3.11"), bill.getDeliveryFee());
        assertEquals(new BigDecimal("23.11"), bill.getFinalTotal());
        Order persisted = fixture.persistedOrder(order.getId());
        assertEquals(OrderStatus.PENDING, persisted.getStatus());
        assertEquals(scheduledFor, ((ScheduledOrder) persisted).getScheduledFor());
        assertSame(bill, persisted.getBill());
        assertTrue(fixture.notifications.messages().isEmpty());
    }

    @Test
    void invalidScheduledOrderIsRejectedWithoutPersistence() {
        Fixture fixture = new Fixture();

        assertThrows(InvalidOrderException.class, () -> fixture.placeOrder(
                OrderType.SCHEDULED, 2, null));

        assertTrue(fixture.orderRepository.findAll().isEmpty());
        assertTrue(fixture.paymentRepository.findAll().isEmpty());
        assertTrue(fixture.notifications.messages().isEmpty());
    }

    private static void assertPayment(Payment payment, Long orderId, BigDecimal amount) {
        assertNotNull(payment.getId());
        assertEquals(orderId, payment.getOrderId());
        assertEquals(PaymentMethod.CASH, payment.getMethod());
        assertEquals(PaymentStatus.PAID, payment.getStatus());
        assertEquals(amount, payment.getAmount());
    }

    private static final class Fixture {
        private final InMemoryUserRepository userRepository = new InMemoryUserRepository();
        private final InMemoryRestaurantRepository restaurantRepository = new InMemoryRestaurantRepository();
        private final InMemoryMenuItemRepository menuRepository = new InMemoryMenuItemRepository();
        private final InMemoryOrderRepository orderRepository = new InMemoryOrderRepository();
        private final InMemoryPaymentRepository paymentRepository = new InMemoryPaymentRepository();
        private final InMemoryDriverRepository driverRepository = new InMemoryDriverRepository();
        private final RecordingNotificationService notifications = new RecordingNotificationService();
        private final User customer = userRepository.save(
                new User("cross-feature-customer", "hash", "Cross Feature Customer", Role.CUSTOMER));
        private final Restaurant restaurant = restaurantRepository.save(
                new Restaurant("Cross Feature Restaurant", true, 0.0, 0.0,
                        5.0, new BigDecimal("10.00")));
        private final MenuItem menuItem = menuRepository.save(
                new MenuItem(restaurant.getId(), "Meal", new BigDecimal("10.00"), true));
        private final Address deliveryAddress = new Address("Delivery Street", "Test City", 0.0, 0.01);
        private final OrderStatusService orderStatusService =
                new OrderStatusService(orderRepository, driverRepository, notifications);
        private final OrderService orderService = new OrderService(userRepository, restaurantRepository,
                orderRepository, new OrderValidator(menuRepository), orderStatusService);
        private final BillingService billingService =
                new BillingService(orderRepository, restaurantRepository, new DeliveryFeeCalculator());
        private final PaymentService paymentService = new PaymentService(orderRepository, paymentRepository);
        private final DeliveryAssignmentService assignmentService =
                new DeliveryAssignmentService(orderRepository, restaurantRepository,
                        driverRepository, notifications);

        private Order placeOrder(OrderType type, int quantity, LocalDateTime scheduledFor) {
            return orderService.placeOrder(type, customer.getId(), restaurant.getId(),
                    Collections.singletonList(new OrderItemRequest(menuItem.getId(), quantity)),
                    deliveryAddress, scheduledFor);
        }

        private BicycleDriver addDriver(BicycleDriver driver) {
            driverRepository.save(driver);
            return driver;
        }

        private com.kareem.fooddelivery.model.MotorcycleDriver addDriver(
                com.kareem.fooddelivery.model.MotorcycleDriver driver) {
            driverRepository.save(driver);
            return driver;
        }

        private Order persistedOrder(Long orderId) {
            return orderRepository.findById(orderId)
                    .orElseThrow(() -> new AssertionError("Order was not persisted: " + orderId));
        }

        private double routeKm(Driver driver, Order order) {
            double pickupKm = DistanceCalculator.distanceKm(driver.getLatitude(), driver.getLongitude(),
                    restaurant.getLatitude(), restaurant.getLongitude());
            double deliveryKm = DistanceCalculator.distanceKm(restaurant.getLatitude(), restaurant.getLongitude(),
                    order.getDeliveryAddress().getLatitude(), order.getDeliveryAddress().getLongitude());
            return pickupKm + deliveryKm;
        }
    }

    private static final class RecordingNotificationService implements NotificationService {
        private final List<String> messages = new ArrayList<>();
        private final List<Long> userIds = new ArrayList<>();

        @Override
        public void send(Long userId, String message) {
            userIds.add(userId);
            messages.add(message);
        }

        private List<String> messages() {
            return messages;
        }

        private List<Long> userIds() {
            return userIds;
        }
    }
}

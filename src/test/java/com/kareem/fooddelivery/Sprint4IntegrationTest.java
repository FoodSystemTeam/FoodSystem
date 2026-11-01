package com.kareem.fooddelivery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.exception.InvalidPaymentException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Bill;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.Payment;
import com.kareem.fooddelivery.model.PaymentMethod;
import com.kareem.fooddelivery.model.PaymentStatus;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.model.Role;
import com.kareem.fooddelivery.model.User;
import com.kareem.fooddelivery.repository.InMemoryMenuItemRepository;
import com.kareem.fooddelivery.repository.InMemoryOrderRepository;
import com.kareem.fooddelivery.repository.InMemoryPaymentRepository;
import com.kareem.fooddelivery.repository.InMemoryRestaurantRepository;
import com.kareem.fooddelivery.repository.InMemoryUserRepository;
import com.kareem.fooddelivery.service.BillingService;
import com.kareem.fooddelivery.service.DeliveryFeeCalculator;
import com.kareem.fooddelivery.service.OrderService;
import com.kareem.fooddelivery.service.OrderValidator;
import com.kareem.fooddelivery.service.PaymentService;
import com.kareem.fooddelivery.strategy.pricing.ExpressPricingStrategy;
import com.kareem.fooddelivery.strategy.pricing.PromotionalPricingStrategy;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class Sprint4IntegrationTest {
    private Fixture fixture;

    @BeforeEach
    void setUp() {
        fixture = new Fixture();
    }

    @Test
    void billsAndPaysValidOrderWithRealRepositoriesAndServices() {
        Order order = fixture.placeOrder(new BigDecimal("10.00"), new BigDecimal("5.00"));

        Bill bill = fixture.billingService.calculateBill(order.getId());

        assertEquals(new BigDecimal("15.00"), bill.getItemsTotal());
        assertEquals(new BigDecimal("2.00"), bill.getDeliveryFee());
        assertEquals(new BigDecimal("0.00"), bill.getDiscount());
        assertEquals(new BigDecimal("17.00"), bill.getFinalTotal());
        assertEquals("NORMAL", bill.getPricingStrategy());
        assertSame(bill, fixture.orderRepository.findById(order.getId()).orElseThrow(
                () -> new AssertionError("Order was not persisted")).getBill());

        Payment payment = fixture.paymentService.payCash(order.getId(), bill.getFinalTotal());

        assertPayment(payment, order.getId(), bill.getFinalTotal(), PaymentStatus.PAID);
        assertSame(payment, fixture.paymentRepository.findById(payment.getId()).orElse(null));
        assertTrue(fixture.paymentService.isPaid(order.getId()));
        assertEquals(Collections.singletonList(payment), fixture.paymentService.getPayments(order.getId()));
    }

    @Test
    void promotionalBillCanBePaidAtTheDiscountedTotal() {
        Order order = fixture.placeOrder(new BigDecimal("25.05"));

        Bill bill = fixture.billingService.calculateBill(order.getId(), new PromotionalPricingStrategy(20));

        assertEquals(new BigDecimal("25.05"), bill.getItemsTotal());
        assertEquals(new BigDecimal("2.00"), bill.getDeliveryFee());
        assertEquals(new BigDecimal("5.01"), bill.getDiscount());
        assertEquals(new BigDecimal("22.04"), bill.getFinalTotal());
        assertEquals("PROMOTIONAL(20%)", bill.getPricingStrategy());

        Payment payment = fixture.paymentService.payCash(order.getId(), new BigDecimal("22.04"));

        assertPayment(payment, order.getId(), new BigDecimal("22.04"), PaymentStatus.PAID);
        assertTrue(fixture.paymentService.isPaid(order.getId()));
        assertEquals(Collections.singletonList(payment), fixture.paymentService.getPayments(order.getId()));
    }

    @Test
    void insufficientPaymentIsRecordedAndValidRetrySucceeds() {
        Order order = fixture.placeOrder(new BigDecimal("15.00"));
        Bill bill = fixture.billingService.calculateBill(order.getId());

        InvalidPaymentException exception = assertThrows(InvalidPaymentException.class,
                () -> fixture.paymentService.payCash(order.getId(), new BigDecimal("16.99")));

        assertEquals("Invalid cash amount. Amount due: 17.00", exception.getMessage());
        List<Payment> afterFailure = fixture.paymentService.getPayments(order.getId());
        assertEquals(1, afterFailure.size());
        assertPayment(afterFailure.get(0), order.getId(), new BigDecimal("16.99"), PaymentStatus.FAILED);
        assertFalse(fixture.paymentService.isPaid(order.getId()));

        Payment retry = fixture.paymentService.payCash(order.getId(), bill.getFinalTotal());

        assertPayment(retry, order.getId(), new BigDecimal("17.00"), PaymentStatus.PAID);
        List<Payment> history = fixture.paymentService.getPayments(order.getId());
        assertEquals(2, history.size());
        assertEquals(Arrays.asList(PaymentStatus.FAILED, PaymentStatus.PAID),
                Arrays.asList(history.get(0).getStatus(), history.get(1).getStatus()));
        assertTrue(fixture.paymentService.isPaid(order.getId()));
    }

    @Test
    void rejectsDuplicatePaymentAfterSuccessfulPayment() {
        Order order = fixture.placeOrder(new BigDecimal("10.00"));
        Bill bill = fixture.billingService.calculateBill(order.getId());
        fixture.paymentService.payCash(order.getId(), bill.getFinalTotal());

        InvalidPaymentException exception = assertThrows(InvalidPaymentException.class,
                () -> fixture.paymentService.payCash(order.getId(), bill.getFinalTotal()));

        assertEquals("Order is already paid", exception.getMessage());
        assertEquals(1, fixture.paymentService.getPayments(order.getId()).size());
    }

    @Test
    void paymentHistoriesRemainAssociatedWithTheirRespectiveOrders() {
        Order firstOrder = fixture.placeOrder(new BigDecimal("10.00"));
        Order secondOrder = fixture.placeOrder(new BigDecimal("20.00"));
        Bill firstBill = fixture.billingService.calculateBill(firstOrder.getId());
        Bill secondBill = fixture.billingService.calculateBill(secondOrder.getId());

        Payment firstPayment = fixture.paymentService.payCash(firstOrder.getId(), firstBill.getFinalTotal());
        Payment secondPayment = fixture.paymentService.payCash(secondOrder.getId(), secondBill.getFinalTotal());

        assertEquals(firstOrder.getId(), firstPayment.getOrderId());
        assertEquals(secondOrder.getId(), secondPayment.getOrderId());
        assertEquals(Collections.singletonList(firstPayment),
                fixture.paymentService.getPayments(firstOrder.getId()));
        assertEquals(Collections.singletonList(secondPayment),
                fixture.paymentService.getPayments(secondOrder.getId()));
    }

    @Test
    void recalculatingBillAfterPaymentCanMakeRecordedPaymentDifferFromCurrentBill() {
        Order order = fixture.placeOrder(new BigDecimal("25.05"));
        Bill originalBill = fixture.billingService.calculateBill(order.getId());
        Payment payment = fixture.paymentService.payCash(order.getId(), originalBill.getFinalTotal());

        Bill recalculatedBill =
                fixture.billingService.calculateBill(order.getId(), new ExpressPricingStrategy());

        assertEquals(new BigDecimal("27.05"), payment.getAmount());
        assertEquals(new BigDecimal("29.05"), recalculatedBill.getFinalTotal());
        assertSame(recalculatedBill,
                fixture.orderRepository.findById(order.getId()).orElseThrow(
                        () -> new AssertionError("Order was not persisted")).getBill());
        assertNotEquals(payment.getAmount(), order.getBill().getFinalTotal());
        assertSame(payment, fixture.paymentRepository.findById(payment.getId()).orElse(null));
        assertTrue(fixture.paymentService.isPaid(order.getId()));
    }

    private static void assertPayment(Payment payment, Long orderId, BigDecimal amount, PaymentStatus status) {
        assertEquals(orderId, payment.getOrderId());
        assertEquals(PaymentMethod.CASH, payment.getMethod());
        assertEquals(amount, payment.getAmount());
        assertEquals(status, payment.getStatus());
    }

    private static final class Fixture {
        private final InMemoryUserRepository userRepository = new InMemoryUserRepository();
        private final InMemoryRestaurantRepository restaurantRepository = new InMemoryRestaurantRepository();
        private final InMemoryMenuItemRepository menuItemRepository = new InMemoryMenuItemRepository();
        private final InMemoryOrderRepository orderRepository = new InMemoryOrderRepository();
        private final InMemoryPaymentRepository paymentRepository = new InMemoryPaymentRepository();
        private final User customer;
        private final Restaurant restaurant;
        private final Address address = new Address("Restaurant Street", "Test City", 0.0, 0.0);
        private final OrderService orderService;
        private final BillingService billingService;
        private final PaymentService paymentService;

        private Fixture() {
            customer = userRepository.save(
                    new User("integration-customer", "test-hash", "Integration Customer", Role.CUSTOMER));
            restaurant = restaurantRepository.save(new Restaurant("Integration Restaurant", true,
                    0.0, 0.0, 5.0, BigDecimal.ZERO));
            orderService = new OrderService(userRepository, restaurantRepository, orderRepository,
                    new OrderValidator(menuItemRepository));
            billingService = new BillingService(orderRepository, restaurantRepository,
                    new DeliveryFeeCalculator());
            paymentService = new PaymentService(orderRepository, paymentRepository);
        }

        private Order placeOrder(BigDecimal... prices) {
            List<OrderItemRequest> requests = new ArrayList<>();
            for (int index = 0; index < prices.length; index++) {
                MenuItem item = menuItemRepository.save(new MenuItem(restaurant.getId(),
                        "Item " + index, prices[index], true));
                requests.add(new OrderItemRequest(item.getId(), 1));
            }
            return orderService.placeOrder(customer.getId(), restaurant.getId(), requests, address);
        }
    }
}

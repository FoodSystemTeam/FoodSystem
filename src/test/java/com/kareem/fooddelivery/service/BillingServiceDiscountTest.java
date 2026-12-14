package com.kareem.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Bill;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderItem;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.repository.OrderRepository;
import com.kareem.fooddelivery.repository.RestaurantRepository;
import com.kareem.fooddelivery.strategy.discount.FixedAmountDiscountStrategy;
import com.kareem.fooddelivery.strategy.discount.NoDiscountStrategy;
import com.kareem.fooddelivery.strategy.discount.PercentageDiscountStrategy;
import com.kareem.fooddelivery.strategy.pricing.NormalPricingStrategy;
import com.kareem.fooddelivery.strategy.pricing.PromotionalPricingStrategy;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BillingServiceDiscountTest {
    private static final Long ORDER_ID = 17L;
    private static final Long RESTAURANT_ID = 8L;

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private RestaurantRepository restaurantRepository;

    private Order order;
    private Restaurant restaurant;
    private BillingService service;

    @BeforeEach
    void setUp() {
        restaurant = new Restaurant(
                "Test Restaurant", true, 0.0, 0.0, 5.0, BigDecimal.ZERO);
        restaurant.setId(RESTAURANT_ID);
        order = orderAt(new BigDecimal("10.00"));
        service = new BillingService(
                orderRepository,
                restaurantRepository,
                new DeliveryFeeCalculator());
    }

    @Test
    void billingWithoutDiscountKeepsExistingNormalBehavior() {
        stubLookups();

        Bill bill = service.calculateBill(ORDER_ID, new NormalPricingStrategy());

        assertEquals(new BigDecimal("10.00"), bill.getItemsTotal());
        assertEquals(new BigDecimal("2.00"), bill.getDeliveryFee());
        assertEquals(new BigDecimal("0.00"), bill.getDiscount());
        assertEquals(new BigDecimal("12.00"), bill.getFinalTotal());
        assertSame(bill, order.getBill());
        verify(orderRepository).save(order);
    }

    @Test
    void noDiscountStrategyProducesNoAdditionalDiscount() {
        stubLookups();

        Bill bill = service.calculateBill(
                ORDER_ID,
                new NormalPricingStrategy(),
                new NoDiscountStrategy());

        assertEquals(new BigDecimal("0.00"), bill.getDiscount());
        assertEquals(new BigDecimal("12.00"), bill.getFinalTotal());
    }

    @Test
    void percentageDiscountReducesItemsSubtotalAndKeepsDeliveryFee() {
        stubLookups();

        Bill bill = service.calculateBill(
                ORDER_ID,
                new NormalPricingStrategy(),
                new PercentageDiscountStrategy(new BigDecimal("10")));

        assertEquals(new BigDecimal("10.00"), bill.getItemsTotal());
        assertEquals(new BigDecimal("2.00"), bill.getDeliveryFee());
        assertEquals(new BigDecimal("1.00"), bill.getDiscount());
        assertEquals(new BigDecimal("11.00"), bill.getFinalTotal());
        assertEquals("NORMAL", bill.getPricingStrategy());
    }

    @Test
    void percentageDiscountRoundingUsesTwoDecimalHalfUp() {
        order = orderAt(new BigDecimal("10.05"));
        stubLookups();

        Bill bill = service.calculateBill(
                ORDER_ID,
                new NormalPricingStrategy(),
                new PercentageDiscountStrategy(new BigDecimal("33.33")));

        assertEquals(new BigDecimal("3.35"), bill.getDiscount());
        assertEquals(new BigDecimal("8.70"), bill.getFinalTotal());
    }

    @Test
    void fixedAmountDiscountReducesBillByConfiguredAmount() {
        stubLookups();

        Bill bill = service.calculateBill(
                ORDER_ID,
                new NormalPricingStrategy(),
                new FixedAmountDiscountStrategy(new BigDecimal("3.25")));

        assertEquals(new BigDecimal("3.25"), bill.getDiscount());
        assertEquals(new BigDecimal("8.75"), bill.getFinalTotal());
    }

    @Test
    void fixedAmountDiscountIsCappedAtItemsSubtotal() {
        stubLookups();

        Bill bill = service.calculateBill(
                ORDER_ID,
                new NormalPricingStrategy(),
                new FixedAmountDiscountStrategy(new BigDecimal("15.00")));

        assertEquals(new BigDecimal("10.00"), bill.getItemsTotal());
        assertEquals(new BigDecimal("10.00"), bill.getDiscount());
        assertEquals(new BigDecimal("2.00"), bill.getFinalTotal());
    }

    @Test
    void combinedPricingAndDiscountStrategiesAreAddedThenCappedAtItemsSubtotal() {
        stubLookups();

        Bill bill = service.calculateBill(
                ORDER_ID,
                new PromotionalPricingStrategy(80),
                new FixedAmountDiscountStrategy(new BigDecimal("5.00")));

        assertEquals(new BigDecimal("10.00"), bill.getItemsTotal());
        assertEquals(new BigDecimal("10.00"), bill.getDiscount());
        assertEquals(new BigDecimal("2.00"), bill.getFinalTotal());
        assertEquals("PROMOTIONAL(80%)", bill.getPricingStrategy());
    }

    @Test
    void fullyDiscountedOrderRetainsDeliveryFeeNotTaxes() {
        stubLookups();

        Bill bill = service.calculateBill(
                ORDER_ID,
                new NormalPricingStrategy(),
                new PercentageDiscountStrategy(new BigDecimal("100")));

        assertEquals(new BigDecimal("10.00"), bill.getDiscount());
        assertEquals(new BigDecimal("2.00"), bill.getDeliveryFee());
        assertEquals(new BigDecimal("2.00"), bill.getFinalTotal());
    }

    @Test
    void zeroItemSubtotalWithFixedDiscountProducesOnlyDeliveryFee() {
        order = orderWithItems(Collections.<OrderItem>emptyList());
        stubLookups();

        Bill bill = service.calculateBill(
                ORDER_ID,
                new NormalPricingStrategy(),
                new FixedAmountDiscountStrategy(new BigDecimal("5.00")));

        assertEquals(BigDecimal.ZERO, bill.getItemsTotal());
        assertEquals(new BigDecimal("0.00"), bill.getDiscount());
        assertEquals(new BigDecimal("2.00"), bill.getDeliveryFee());
        assertEquals(new BigDecimal("2.00"), bill.getFinalTotal());
    }

    @Test
    void fixedDiscountConfiguredWithMorePrecisionIsRoundedBeforeBilling() {
        stubLookups();

        Bill bill = service.calculateBill(
                ORDER_ID,
                new NormalPricingStrategy(),
                new FixedAmountDiscountStrategy(new BigDecimal("1.005")));

        assertEquals(new BigDecimal("1.01"), bill.getDiscount());
        assertEquals(new BigDecimal("10.99"), bill.getFinalTotal());
    }

    @Test
    void negativeSubtotalDiscountIsClampedToNonnegativeSubtotalAndFinalTotal() {
        order = orderAt(new BigDecimal("-10.00"));
        stubLookups();

        Bill bill = service.calculateBill(
                ORDER_ID,
                new NormalPricingStrategy(),
                new FixedAmountDiscountStrategy(new BigDecimal("5.00")));

        assertEquals(new BigDecimal("-10.00"), bill.getItemsTotal());
        assertEquals(new BigDecimal("0.00"), bill.getDiscount());
        assertEquals(new BigDecimal("2.00"), bill.getDeliveryFee());
        assertEquals(new BigDecimal("0.00"), bill.getFinalTotal());
    }

    @Test
    void nullDiscountStrategyIsRejectedBeforeRepositoryAccess() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.calculateBill(
                        ORDER_ID,
                        new NormalPricingStrategy(),
                        null));

        assertEquals("Discount strategy is required", exception.getMessage());
        verify(orderRepository, never()).findById(any());
        verify(restaurantRepository, never()).findById(any());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void nullPricingStrategyIsRejectedBeforeRepositoryAccessWithDiscountPresent() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.calculateBill(
                        ORDER_ID,
                        null,
                        new NoDiscountStrategy()));

        assertEquals("Pricing strategy is required", exception.getMessage());
        verify(orderRepository, never()).findById(any());
        verify(restaurantRepository, never()).findById(any());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void oldTwoArgumentOverloadRemainsEquivalentToNoAdditionalDiscount() {
        stubLookups();

        Bill bill = service.calculateBill(ORDER_ID, new NormalPricingStrategy());

        assertEquals(new BigDecimal("0.00"), bill.getDiscount());
        assertEquals(new BigDecimal("12.00"), bill.getFinalTotal());
    }

    @Test
    void billAndOrderAreSavedWithCombinedDiscount() {
        stubLookups();

        Bill bill = service.calculateBill(
                ORDER_ID,
                new NormalPricingStrategy(),
                new PercentageDiscountStrategy(new BigDecimal("25")));

        ArgumentCaptor<Order> savedOrder = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(savedOrder.capture());
        assertSame(order, savedOrder.getValue());
        assertSame(bill, savedOrder.getValue().getBill());
    }

    private void stubLookups() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));
        when(restaurantRepository.findById(RESTAURANT_ID)).thenReturn(Optional.of(restaurant));
    }

    private Order orderAt(BigDecimal unitPrice) {
        return orderWithItems(Collections.singletonList(
                new OrderItem(1L, "Meal", unitPrice, 1)));
    }

    private Order orderWithItems(java.util.List<OrderItem> items) {
        Order result = new Order(
                3L,
                RESTAURANT_ID,
                items,
                new Address("Same location", "Test City", 0.0, 0.0));
        result.setId(ORDER_ID);
        result.setStatus(OrderStatus.PENDING);
        return result;
    }
}

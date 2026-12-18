package com.kareem.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kareem.fooddelivery.exception.IllegalOrderStateException;
import com.kareem.fooddelivery.exception.NotFoundException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Bill;
import com.kareem.fooddelivery.model.ExpressOrder;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderItem;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.repository.OrderRepository;
import com.kareem.fooddelivery.repository.RestaurantRepository;
import com.kareem.fooddelivery.strategy.pricing.ExpressPricingStrategy;
import com.kareem.fooddelivery.strategy.pricing.NormalPricingStrategy;
import com.kareem.fooddelivery.strategy.pricing.PeakHourPricingStrategy;
import com.kareem.fooddelivery.strategy.pricing.PromotionalPricingStrategy;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BillingServiceTest {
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
        restaurant = restaurantAt(0.0, 0.0);
        order = orderAt(new Address("Same location", "Test City", 0.0, 0.0));
        service = new BillingService(orderRepository, restaurantRepository, new DeliveryFeeCalculator());
    }

    @Test
    void calculatesDefaultNormalBillAttachesItAndPersistsTheOrder() {
        stubSuccessfulLookups();

        Bill bill = service.calculateBill(ORDER_ID);

        assertEquals(new BigDecimal("10.00"), bill.getItemsTotal());
        assertEquals(new BigDecimal("2.00"), bill.getDeliveryFee());
        assertEquals(new BigDecimal("0.00"), bill.getDiscount());
        assertEquals(new BigDecimal("12.00"), bill.getFinalTotal());
        assertEquals("NORMAL", bill.getPricingStrategy());
        assertSame(bill, order.getBill());

        ArgumentCaptor<Order> savedOrder = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(savedOrder.capture());
        assertSame(order, savedOrder.getValue());
        assertSame(bill, savedOrder.getValue().getBill());
        verify(orderRepository).findById(ORDER_ID);
        verify(restaurantRepository).findById(RESTAURANT_ID);
    }

    @Test
    void calculatesDistanceBasedFeeForOneDegreeOfLongitudeAtTheEquator() {
        order = orderAt(new Address("One degree away", "Test City", 0.0, 1.0));
        stubSuccessfulLookups();

        Bill bill = service.calculateBill(ORDER_ID);

        assertEquals(new BigDecimal("10.00"), bill.getItemsTotal());
        assertEquals(new BigDecimal("113.19"), bill.getDeliveryFee());
        assertEquals(new BigDecimal("123.19"), bill.getFinalTotal());
        assertSame(bill, order.getBill());
    }

    @Test
    void normalPricingStrategyCanBeSelectedExplicitly() {
        stubSuccessfulLookups();

        Bill bill = service.calculateBill(ORDER_ID, new NormalPricingStrategy());

        assertEquals(new BigDecimal("2.00"), bill.getDeliveryFee());
        assertEquals(BigDecimal.ZERO.setScale(2), bill.getDiscount());
        assertEquals("NORMAL", bill.getPricingStrategy());
    }

    @Test
    void expressPricingDoublesTheBaseFee() {
        stubSuccessfulLookups();

        Bill bill = service.calculateBill(ORDER_ID, new ExpressPricingStrategy());

        assertEquals(new BigDecimal("4.00"), bill.getDeliveryFee());
        assertEquals(new BigDecimal("14.00"), bill.getFinalTotal());
        assertEquals("EXPRESS", bill.getPricingStrategy());
    }

    @Test
    void expressOrderSurchargeIsIncludedInBilling() {
        order = new ExpressOrder(3L, RESTAURANT_ID,
                Collections.singletonList(new OrderItem(1L, "Meal", new BigDecimal("10.00"), 1)),
                new Address("Same location", "Test City", 0.0, 0.0));
        stubSuccessfulLookups();

        Bill bill = service.calculateBill(ORDER_ID);

        assertEquals(new BigDecimal("7.00"), bill.getDeliveryFee());
        assertEquals(new BigDecimal("17.00"), bill.getFinalTotal());
        assertSame(bill, order.getBill());
    }

    @Test
    void peakHourIntermediatePrecisionIsRoundedToCurrencyPrecisionInBill() {
        stubSuccessfulLookups();
        DeliveryFeeCalculator feeCalculator = org.mockito.Mockito.mock(DeliveryFeeCalculator.class);
        when(feeCalculator.calculate(anyDouble())).thenReturn(new BigDecimal("1.01"));
        BillingService roundingService =
                new BillingService(orderRepository, restaurantRepository, feeCalculator);

        Bill bill = roundingService.calculateBill(ORDER_ID, new PeakHourPricingStrategy());

        assertEquals(new BigDecimal("1.52"), bill.getDeliveryFee());
        assertEquals(new BigDecimal("11.52"), bill.getFinalTotal());
        assertEquals("PEAK_HOUR", bill.getPricingStrategy());
    }

    @Test
    void promotionalDiscountIsAppliedToItemsAndDoesNotReduceDeliveryFee() {
        order = orderAt(new Address("Same location", "Test City", 0.0, 0.0),
                new BigDecimal("10.05"));
        stubSuccessfulLookups();

        Bill bill = service.calculateBill(ORDER_ID, new PromotionalPricingStrategy(10));

        assertEquals(new BigDecimal("10.05"), bill.getItemsTotal());
        assertEquals(new BigDecimal("2.00"), bill.getDeliveryFee());
        assertEquals(new BigDecimal("1.01"), bill.getDiscount());
        assertEquals(new BigDecimal("11.04"), bill.getFinalTotal());
        assertEquals("PROMOTIONAL(10%)", bill.getPricingStrategy());
    }

    @Test
    void oneHundredPercentPromotionLeavesOnlyTheDeliveryFeeDue() {
        stubSuccessfulLookups();

        Bill bill = service.calculateBill(ORDER_ID, new PromotionalPricingStrategy(100));

        assertEquals(new BigDecimal("10.00"), bill.getItemsTotal());
        assertEquals(new BigDecimal("2.00"), bill.getDeliveryFee());
        assertEquals(new BigDecimal("10.00"), bill.getDiscount());
        assertEquals(new BigDecimal("2.00"), bill.getFinalTotal());
    }

    @Test
    void appliesCustomDeliveryFeeRatesBeforePricing() {
        stubSuccessfulLookups();

        BillingService customFeeService = new BillingService(orderRepository, restaurantRepository,
                new DeliveryFeeCalculator(new BigDecimal("5.25"), new BigDecimal("0.75")));

        Bill bill = customFeeService.calculateBill(ORDER_ID);

        assertEquals(new BigDecimal("5.25"), bill.getDeliveryFee());
        assertEquals(new BigDecimal("15.25"), bill.getFinalTotal());
    }

    @Test
    void roundsFinalTotalHalfUpWhenItemSubtotalHasFractionalCents() {
        order = orderAt(new Address("Same location", "Test City", 0.0, 0.0),
                new BigDecimal("1.005"));
        stubSuccessfulLookups();

        Bill bill = service.calculateBill(ORDER_ID);

        assertEquals(new BigDecimal("1.005"), bill.getItemsTotal());
        assertEquals(new BigDecimal("2.00"), bill.getDeliveryFee());
        assertEquals(new BigDecimal("3.01"), bill.getFinalTotal());
    }

    @Test
    void permitsZeroItemSubtotalAndStillBillsTheDeliveryFee() {
        order = orderWithItems(Collections.<OrderItem>emptyList(),
                new Address("Same location", "Test City", 0.0, 0.0));
        stubSuccessfulLookups();

        Bill bill = service.calculateBill(ORDER_ID, new PromotionalPricingStrategy(100));

        assertEquals(BigDecimal.ZERO, bill.getItemsTotal());
        assertEquals(new BigDecimal("0.00"), bill.getDiscount());
        assertEquals(new BigDecimal("2.00"), bill.getDeliveryFee());
        assertEquals(new BigDecimal("2.00"), bill.getFinalTotal());
    }

    @Test
    void recalculatingBillReplacesThePreviousBill() {
        Bill previous = new Bill(new BigDecimal("10.00"), new BigDecimal("2.00"),
                BigDecimal.ZERO, new BigDecimal("12.00"), "OLD");
        order.setBill(previous);
        stubSuccessfulLookups();

        Bill replacement = service.calculateBill(ORDER_ID, new ExpressPricingStrategy());

        assertNotSame(previous, replacement);
        assertSame(replacement, order.getBill());
        assertEquals("EXPRESS", order.getBill().getPricingStrategy());
    }

    @Test
    void replacesExistingBillWithRecalculatedPromotionalBreakdown() {
        Bill previous = new Bill(new BigDecimal("10.00"), new BigDecimal("2.00"),
                BigDecimal.ZERO, new BigDecimal("12.00"), "NORMAL");
        order.setBill(previous);
        stubSuccessfulLookups();

        Bill replacement = service.calculateBill(ORDER_ID, new PromotionalPricingStrategy(10));

        assertNotSame(previous, replacement);
        assertSame(replacement, order.getBill());
        verify(orderRepository).save(order);
    }

    @Test
    void rejectsNonexistentOrderWithoutLookingUpRestaurantOrSaving() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.calculateBill(ORDER_ID));

        verify(restaurantRepository, never()).findById(any());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void rejectsNonexistentRestaurantWithoutSavingOrder() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));
        when(restaurantRepository.findById(RESTAURANT_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.calculateBill(ORDER_ID));

        verify(orderRepository).findById(ORDER_ID);
        verify(restaurantRepository).findById(RESTAURANT_ID);
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void rejectsNullPricingStrategyBeforeRepositoryAccess() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.calculateBill(ORDER_ID, null));

        assertEquals("Pricing strategy is required", exception.getMessage());
        verify(orderRepository, never()).findById(any());
        verify(restaurantRepository, never()).findById(any());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"CANCELLED", "DELIVERED"})
    void rejectsBillingForFinalOrdersWithoutRestaurantLookupOrSave(OrderStatus status) {
        order.setStatus(status);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        IllegalOrderStateException exception = assertThrows(IllegalOrderStateException.class,
                () -> service.calculateBill(ORDER_ID));

        assertEquals("Order is " + status + " and cannot be modified", exception.getMessage());
        verify(orderRepository).findById(ORDER_ID);
        verify(restaurantRepository, never()).findById(any());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void restoresPreviousBillAndPropagatesOrderSaveFailure() {
        Bill previous = new Bill(new BigDecimal("8.00"), new BigDecimal("2.00"),
                BigDecimal.ZERO, new BigDecimal("10.00"), "PREVIOUS");
        order.setBill(previous);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));
        when(restaurantRepository.findById(RESTAURANT_ID)).thenReturn(Optional.of(restaurant));
        IllegalStateException failure = new IllegalStateException("order store unavailable");
        when(orderRepository.save(order)).thenThrow(failure);

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> service.calculateBill(ORDER_ID));

        assertSame(failure, exception);
        assertSame(previous, order.getBill());
        verify(orderRepository).save(order);
    }

    private Order orderAt(Address address) {
        return orderAt(address, new BigDecimal("10.00"));
    }

    private Order orderAt(Address address, BigDecimal unitPrice) {
        return orderWithItems(Collections.singletonList(
                new OrderItem(1L, "Meal", unitPrice, 1)), address);
    }

    private Order orderWithItems(java.util.List<OrderItem> items, Address address) {
        Order result = new Order(3L, RESTAURANT_ID, items, address);
        result.setId(ORDER_ID);
        return result;
    }

    private void stubSuccessfulLookups() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));
        when(restaurantRepository.findById(RESTAURANT_ID)).thenReturn(Optional.of(restaurant));
    }

    private static Restaurant restaurantAt(double latitude, double longitude) {
        return new Restaurant("Test Restaurant", true, latitude, longitude, 10.0, BigDecimal.ZERO);
    }
}

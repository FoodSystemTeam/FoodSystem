package com.kareem.fooddelivery.service;

import com.kareem.fooddelivery.exception.IllegalOrderStateException;
import com.kareem.fooddelivery.exception.NotFoundException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Bill;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.repository.OrderRepository;
import com.kareem.fooddelivery.repository.RestaurantRepository;
import com.kareem.fooddelivery.strategy.pricing.NormalPricingStrategy;
import com.kareem.fooddelivery.strategy.pricing.PricingStrategy;
import com.kareem.fooddelivery.strategy.pricing.DeliveryPricingStrategy;
import com.kareem.fooddelivery.strategy.discount.DiscountStrategy;
import com.kareem.fooddelivery.util.DistanceCalculator;
import com.kareem.fooddelivery.util.Money;
import java.math.BigDecimal;

/** US4.2 delivery cost + US4.3 dynamic pricing. Calling it again replaces the order's bill. */
public class BillingService {
    private final OrderRepository orderRepository;
    private final RestaurantRepository restaurantRepository;
    private final DeliveryPricingStrategy feeCalculator;

    public BillingService(OrderRepository orderRepository, RestaurantRepository restaurantRepository,
                          DeliveryFeeCalculator feeCalculator) {
        this(orderRepository, restaurantRepository, (DeliveryPricingStrategy) feeCalculator);
    }

    public BillingService(OrderRepository orderRepository, RestaurantRepository restaurantRepository,
                          DeliveryPricingStrategy feeCalculator) {
        this.orderRepository = orderRepository;
        this.restaurantRepository = restaurantRepository;
        this.feeCalculator = java.util.Objects.requireNonNull(feeCalculator, "feeCalculator");
    }

    public Bill calculateBill(Long orderId) {
        return calculateBill(orderId, new NormalPricingStrategy());
    }

    public Bill calculateBill(Long orderId, PricingStrategy strategy) {
        return calculateBillInternal(orderId, strategy, null);
    }

    public Bill calculateBill(Long orderId, PricingStrategy strategy, DiscountStrategy discountStrategy) {
        if (discountStrategy == null) {
            throw new IllegalArgumentException("Discount strategy is required");
        }
        return calculateBillInternal(orderId, strategy, discountStrategy);
    }

    private Bill calculateBillInternal(Long orderId, PricingStrategy strategy, DiscountStrategy discountStrategy) {
        if (strategy == null) {
            throw new IllegalArgumentException("Pricing strategy is required");
        }
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException(ServiceMessages.ORDER_NOT_FOUND + orderId));
        if (order.getStatus().isFinal()) {
            throw new IllegalOrderStateException("Order is " + order.getStatus() + " and cannot be modified");
        }
        Restaurant restaurant = restaurantRepository.findById(order.getRestaurantId())
                .orElseThrow(() -> new NotFoundException(ServiceMessages.RESTAURANT_NOT_FOUND + order.getRestaurantId()));

        Address to = order.getDeliveryAddress();
        double km = DistanceCalculator.distanceKm(restaurant.getLatitude(), restaurant.getLongitude(),
                to.getLatitude(), to.getLongitude());

        BigDecimal itemsTotal = order.getTotal();
        BigDecimal baseFee = feeCalculator.calculate(km).add(order.getAdditionalDeliveryFee());
        BigDecimal deliveryFee = Money.round(strategy.adjustDeliveryFee(baseFee));
        BigDecimal discount = Money.round(strategy.calculateDiscount(itemsTotal));
        if (discountStrategy != null) {
            discount = Money.round(discount.add(discountStrategy.calculateDiscount(itemsTotal)))
                    .max(BigDecimal.ZERO).min(Money.round(itemsTotal.max(BigDecimal.ZERO)));
        }
        BigDecimal finalTotal = itemsTotal.add(deliveryFee).subtract(discount).max(BigDecimal.ZERO);

        Bill bill = new Bill(itemsTotal, deliveryFee, discount, Money.round(finalTotal), strategy.getName());
        Bill previousBill = order.getBill();
        order.setBill(bill);
        try {
            orderRepository.save(order);
        } catch (RuntimeException failure) {
            PersistenceRollback.restore(failure, () -> order.setBill(previousBill));
            throw failure;
        }
        return bill;
    }
}

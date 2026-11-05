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
import com.kareem.fooddelivery.util.DistanceCalculator;
import com.kareem.fooddelivery.util.Money;
import java.math.BigDecimal;

/** US4.2 delivery cost + US4.3 dynamic pricing. Calling it again replaces the order's bill. */
public class BillingService {
    private final OrderRepository orderRepository;
    private final RestaurantRepository restaurantRepository;
    private final DeliveryFeeCalculator feeCalculator;

    public BillingService(OrderRepository orderRepository, RestaurantRepository restaurantRepository,
                          DeliveryFeeCalculator feeCalculator) {
        this.orderRepository = orderRepository;
        this.restaurantRepository = restaurantRepository;
        this.feeCalculator = feeCalculator;
    }

    public Bill calculateBill(Long orderId) {
        return calculateBill(orderId, new NormalPricingStrategy());
    }

    public Bill calculateBill(Long orderId, PricingStrategy strategy) {
        if (strategy == null) {
            throw new IllegalArgumentException("Pricing strategy is required");
        }
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order not found: " + orderId));
        if (order.getStatus().isFinal()) {
            throw new IllegalOrderStateException("Order is " + order.getStatus() + " and cannot be modified");
        }
        Restaurant restaurant = restaurantRepository.findById(order.getRestaurantId())
                .orElseThrow(() -> new NotFoundException("Restaurant not found: " + order.getRestaurantId()));

        Address to = order.getDeliveryAddress();
        double km = DistanceCalculator.distanceKm(restaurant.getLatitude(), restaurant.getLongitude(),
                to.getLatitude(), to.getLongitude());

        BigDecimal itemsTotal = order.getTotal();
        BigDecimal baseFee = feeCalculator.calculate(km).add(order.getAdditionalDeliveryFee());
        BigDecimal deliveryFee = Money.round(strategy.adjustDeliveryFee(baseFee));
        BigDecimal discount = Money.round(strategy.calculateDiscount(itemsTotal));
        BigDecimal finalTotal = itemsTotal.add(deliveryFee).subtract(discount).max(BigDecimal.ZERO);

        Bill bill = new Bill(itemsTotal, deliveryFee, discount, Money.round(finalTotal), strategy.getName());
        order.setBill(bill);
        orderRepository.save(order);
        return bill;
    }
}

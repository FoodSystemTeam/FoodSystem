package com.kareem.fooddelivery.service;

import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.exception.IllegalOrderStateException;
import com.kareem.fooddelivery.exception.InvalidOrderException;
import com.kareem.fooddelivery.exception.NotFoundException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderItem;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.model.Role;
import com.kareem.fooddelivery.model.User;
import com.kareem.fooddelivery.repository.OrderRepository;
import com.kareem.fooddelivery.repository.RestaurantRepository;
import com.kareem.fooddelivery.repository.UserRepository;
import java.util.List;

/** US2.1 place order, US2.4 cancel order. */
public class OrderService {
    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;
    private final OrderRepository orderRepository;
    private final OrderValidator validator;

    public OrderService(UserRepository userRepository, RestaurantRepository restaurantRepository,
                        OrderRepository orderRepository, OrderValidator validator) {
        this.userRepository = userRepository;
        this.restaurantRepository = restaurantRepository;
        this.orderRepository = orderRepository;
        this.validator = validator;
    }

    public Order placeOrder(Long customerId, Long restaurantId,
                            List<OrderItemRequest> requests, Address address) {
        User customer = userRepository.findById(customerId)
                .orElseThrow(() -> new NotFoundException("User not found: " + customerId));
        if (customer.getRole() != Role.CUSTOMER) {
            throw new InvalidOrderException("Only customers can place orders");
        }
        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new NotFoundException("Restaurant not found: " + restaurantId));
        if (!restaurant.isOpen()) {
            throw new InvalidOrderException("Restaurant is closed");
        }

        List<OrderItem> items = validator.validateAndBuildItems(restaurant, requests);
        Order order = new Order(customerId, restaurantId, items, address);
        validator.validateDeliveryPolicies(restaurant, address, order.getTotal());

        return orderRepository.save(order); // status is PENDING by construction
    }

    public Order cancelOrder(Long orderId) {
        Order order = getOrder(orderId);
        if (!order.getStatus().isCancellable()) {
            throw new IllegalOrderStateException(
                    "Order cannot be cancelled in status " + order.getStatus());
        }
        order.setStatus(OrderStatus.CANCELLED);
        return orderRepository.save(order);
    }

    public Order getOrder(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order not found: " + orderId));
    }
}

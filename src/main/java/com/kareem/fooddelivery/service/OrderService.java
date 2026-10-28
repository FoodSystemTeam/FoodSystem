package com.kareem.fooddelivery.service;

import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.exception.IllegalOrderStateException;
import com.kareem.fooddelivery.exception.InvalidOrderException;
import com.kareem.fooddelivery.exception.NotFoundException;
import com.kareem.fooddelivery.factory.OrderFactory;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderItem;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.OrderType;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.model.Role;
import com.kareem.fooddelivery.model.User;
import com.kareem.fooddelivery.repository.InMemoryDriverRepository;
import com.kareem.fooddelivery.repository.OrderRepository;
import com.kareem.fooddelivery.repository.RestaurantRepository;
import com.kareem.fooddelivery.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.List;

/** US2.1 place order, US2.4 cancel order, US5.1/5.2 order types. */
public class OrderService {
    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;
    private final OrderRepository orderRepository;
    private final OrderValidator validator;
    private final OrderStatusService statusService;
    private final OrderFactory orderFactory;

    /** Sprint 2 constructor, still works: status changes just don't notify anyone. */
    public OrderService(UserRepository userRepository, RestaurantRepository restaurantRepository,
                        OrderRepository orderRepository, OrderValidator validator) {
        this(userRepository, restaurantRepository, orderRepository, validator,
                new OrderStatusService(orderRepository, new InMemoryDriverRepository(), (userId, message) -> { }));
    }

    /** Sprint 3 constructor. */
    public OrderService(UserRepository userRepository, RestaurantRepository restaurantRepository,
                        OrderRepository orderRepository, OrderValidator validator,
                        OrderStatusService statusService) {
        this(userRepository, restaurantRepository, orderRepository, validator, statusService, new OrderFactory());
    }

    public OrderService(UserRepository userRepository, RestaurantRepository restaurantRepository,
                        OrderRepository orderRepository, OrderValidator validator,
                        OrderStatusService statusService, OrderFactory orderFactory) {
        this.userRepository = userRepository;
        this.restaurantRepository = restaurantRepository;
        this.orderRepository = orderRepository;
        this.validator = validator;
        this.statusService = statusService;
        this.orderFactory = orderFactory;
    }

    /** Standard order (Sprint 2 signature). */
    public Order placeOrder(Long customerId, Long restaurantId,
                            List<OrderItemRequest> requests, Address address) {
        return placeOrder(OrderType.STANDARD, customerId, restaurantId, requests, address, null);
    }

    /** scheduledFor is only used (and required) for SCHEDULED orders. */
    public Order placeOrder(OrderType type, Long customerId, Long restaurantId,
                            List<OrderItemRequest> requests, Address address, LocalDateTime scheduledFor) {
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
        Order order = orderFactory.create(type, customerId, restaurantId, items, address, scheduledFor);
        order.validateTypeRules();
        validator.validateDeliveryPolicies(restaurant, address, order.getTotal());

        return orderRepository.save(order); // status is PENDING by construction
    }

    public Order cancelOrder(Long orderId) {
        Order order = getOrder(orderId);
        if (!order.getStatus().isCancellable()) {
            throw new IllegalOrderStateException(
                    "Order cannot be cancelled in status " + order.getStatus());
        }
        return statusService.applyStatus(order, OrderStatus.CANCELLED);
    }

    public Order getOrder(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order not found: " + orderId));
    }
}

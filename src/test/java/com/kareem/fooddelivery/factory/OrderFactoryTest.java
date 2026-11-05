package com.kareem.fooddelivery.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.kareem.fooddelivery.exception.InvalidOrderException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.ExpressOrder;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderItem;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.OrderType;
import com.kareem.fooddelivery.model.ScheduledOrder;
import com.kareem.fooddelivery.model.StandardOrder;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OrderFactoryTest {
    private static final Long CUSTOMER_ID = 21L;
    private static final Long RESTAURANT_ID = 31L;

    private final OrderFactory factory = new OrderFactory();
    private List<OrderItem> items;
    private Address address;

    @BeforeEach
    void setUp() {
        items = Arrays.asList(
                new OrderItem(11L, "Soup", new BigDecimal("3.25"), 2),
                new OrderItem(12L, "Bread", new BigDecimal("1.50"), 1));
        address = new Address("Main St", "Test City", 32.0, 35.0);
    }

    @Test
    void createsInitializedStandardOrderAndPreservesCommonArguments() {
        Order order = factory.create(OrderType.STANDARD, CUSTOMER_ID, RESTAURANT_ID,
                items, address, null);

        assertInstanceOf(StandardOrder.class, order);
        assertEquals(OrderType.STANDARD, order.getType());
        assertCommonOrderProperties(order);
        assertEquals(BigDecimal.ZERO, order.getAdditionalDeliveryFee());
    }

    @Test
    void createsInitializedExpressOrderAndPreservesCommonArguments() {
        Order order = factory.create(OrderType.EXPRESS, CUSTOMER_ID, RESTAURANT_ID,
                items, address, null);

        assertInstanceOf(ExpressOrder.class, order);
        assertEquals(OrderType.EXPRESS, order.getType());
        assertCommonOrderProperties(order);
        assertEquals(new BigDecimal("5.00"), order.getAdditionalDeliveryFee());
    }

    @Test
    void createsScheduledOrderAndPreservesScheduleAndCommonArguments() {
        LocalDateTime scheduledFor = LocalDateTime.now().plusHours(2);

        Order order = factory.create(OrderType.SCHEDULED, CUSTOMER_ID, RESTAURANT_ID,
                items, address, scheduledFor);

        assertInstanceOf(ScheduledOrder.class, order);
        assertEquals(OrderType.SCHEDULED, order.getType());
        assertCommonOrderProperties(order);
        assertEquals(scheduledFor, ((ScheduledOrder) order).getScheduledFor());
        order.validateTypeRules();
    }

    @Test
    void nonScheduledTypesIgnoreSuppliedSchedule() {
        LocalDateTime pastSchedule = LocalDateTime.now().minusDays(1);

        Order standard = factory.create(OrderType.STANDARD, CUSTOMER_ID, RESTAURANT_ID,
                items, address, pastSchedule);
        Order express = factory.create(OrderType.EXPRESS, CUSTOMER_ID, RESTAURANT_ID,
                items, address, pastSchedule);

        assertInstanceOf(StandardOrder.class, standard);
        assertInstanceOf(ExpressOrder.class, express);
        assertCommonOrderProperties(standard);
        assertCommonOrderProperties(express);
    }

    @Test
    void rejectsNullOrderTypeWithInvalidOrderException() {
        InvalidOrderException exception = assertThrows(InvalidOrderException.class,
                () -> factory.create(null, CUSTOMER_ID, RESTAURANT_ID, items, address, null));

        assertEquals("Order type is required", exception.getMessage());
    }

    private void assertCommonOrderProperties(Order order) {
        assertEquals(CUSTOMER_ID, order.getCustomerId());
        assertEquals(RESTAURANT_ID, order.getRestaurantId());
        assertEquals(items, order.getItems());
        assertSame(address, order.getDeliveryAddress());
        assertEquals(OrderStatus.PENDING, order.getStatus());
        assertEquals(new BigDecimal("8.00"), order.getTotal());
        assertEquals(3, order.getTotalQuantity());
    }
}

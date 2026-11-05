package com.kareem.fooddelivery.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class StandardOrderTest {
    @Test
    void reportsStandardTypeAndInheritsOrderPropertiesAndInitialState() {
        List<OrderItem> items = Arrays.asList(
                new OrderItem(11L, "Soup", new BigDecimal("3.25"), 2),
                new OrderItem(12L, "Bread", new BigDecimal("1.50"), 1));
        Address address = new Address("Main St", "Test City", 32.0, 35.0);

        StandardOrder order = new StandardOrder(21L, 31L, items, address);

        assertEquals(OrderType.STANDARD, order.getType());
        assertEquals(21L, order.getCustomerId());
        assertEquals(31L, order.getRestaurantId());
        assertEquals(items, order.getItems());
        assertSame(address, order.getDeliveryAddress());
        assertEquals(OrderStatus.PENDING, order.getStatus());
        assertEquals(new BigDecimal("8.00"), order.getTotal());
        assertEquals(3, order.getTotalQuantity());
        assertEquals(BigDecimal.ZERO, order.getAdditionalDeliveryFee());
    }

    @Test
    void standardTypeValidationAcceptsWithoutAdditionalRules() {
        StandardOrder order = new StandardOrder(21L, 31L,
                Arrays.asList(new OrderItem(11L, "Soup", new BigDecimal("3.25"), 1)),
                new Address("Main St", "Test City", 32.0, 35.0));

        order.validateTypeRules();
    }

    @Test
    void inheritedItemsCollectionCannotBeMutated() {
        StandardOrder order = new StandardOrder(21L, 31L,
                Arrays.asList(new OrderItem(11L, "Soup", new BigDecimal("3.25"), 1)),
                new Address("Main St", "Test City", 32.0, 35.0));

        assertThrows(UnsupportedOperationException.class,
                () -> order.getItems().add(new OrderItem(12L, "Bread", BigDecimal.ONE, 1)));
    }
}

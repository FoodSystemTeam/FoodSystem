package com.kareem.fooddelivery.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.kareem.fooddelivery.exception.InvalidOrderException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class ScheduledOrderTest {
    @Test
    void storesScheduleAndAcceptsFutureDeliveryTime() {
        LocalDateTime scheduledFor = LocalDateTime.now().plusHours(1);
        Address address = new Address("Main St", "Test City", 32.0, 35.0);
        ScheduledOrder order = new ScheduledOrder(21L, 31L,
                Arrays.asList(new OrderItem(11L, "Soup", new BigDecimal("3.25"), 2)),
                address, scheduledFor);

        assertEquals(OrderType.SCHEDULED, order.getType());
        assertEquals(scheduledFor, order.getScheduledFor());
        assertEquals(21L, order.getCustomerId());
        assertEquals(31L, order.getRestaurantId());
        assertSame(address, order.getDeliveryAddress());
        assertEquals(OrderStatus.PENDING, order.getStatus());
        assertEquals(new BigDecimal("6.50"), order.getTotal());
        assertEquals(2, order.getTotalQuantity());
        order.validateTypeRules();
    }

    @Test
    void rejectsPastDeliveryTimeWithInvalidOrderException() {
        ScheduledOrder order = scheduledOrder(LocalDateTime.now().minusDays(1));

        InvalidOrderException exception = assertThrows(InvalidOrderException.class, order::validateTypeRules);

        assertEquals("Scheduled orders require a future delivery time", exception.getMessage());
    }

    @Test
    void rejectsScheduleCapturedAtCurrentTimeBecauseItIsNotFutureAtValidation() {
        LocalDateTime validationBoundary = LocalDateTime.now();
        ScheduledOrder order = scheduledOrder(validationBoundary);

        InvalidOrderException exception = assertThrows(InvalidOrderException.class, order::validateTypeRules);

        assertEquals("Scheduled orders require a future delivery time", exception.getMessage());
    }

    @Test
    void rejectsNullDeliveryTimeWithInvalidOrderException() {
        ScheduledOrder order = scheduledOrder(null);

        InvalidOrderException exception = assertThrows(InvalidOrderException.class, order::validateTypeRules);

        assertEquals("Scheduled orders require a future delivery time", exception.getMessage());
    }

    private static ScheduledOrder scheduledOrder(LocalDateTime scheduledFor) {
        return new ScheduledOrder(21L, 31L,
                Arrays.asList(new OrderItem(11L, "Soup", BigDecimal.ONE, 1)),
                new Address("Main St", "Test City", 32.0, 35.0), scheduledFor);
    }
}

package com.kareem.fooddelivery.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CheckoutSessionTest {
    @Test
    void activeOrderCannotBeReplacedUntilItsMatchingIdIsCleared() {
        CheckoutSession session = new CheckoutSession();
        session.startOrder(42L);

        assertThrows(IllegalStateException.class, () -> session.startOrder(43L));
        session.clearIfOrder(43L);
        assertEquals(42L, session.getOrderId());
        assertTrue(session.hasActiveOrder());

        session.clearIfOrder(42L);

        assertFalse(session.hasActiveOrder());
        assertNull(session.getOrderId());
    }

    @Test
    void nullOrderIdCannotCreateAnActiveCheckout() {
        CheckoutSession session = new CheckoutSession();

        assertThrows(NullPointerException.class, () -> session.startOrder(null));

        assertFalse(session.hasActiveOrder());
    }
}

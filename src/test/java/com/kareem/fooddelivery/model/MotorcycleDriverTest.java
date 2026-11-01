package com.kareem.fooddelivery.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MotorcycleDriverTest {
    @Test
    void reportsSpeedAndInheritsDriverProperties() {
        MotorcycleDriver driver = new MotorcycleDriver("Motorcycle", 32.1, 35.2);
        driver.setId(8L);

        assertEquals(8L, driver.getId());
        assertEquals("Motorcycle", driver.getName());
        assertEquals(32.1, driver.getLatitude());
        assertEquals(35.2, driver.getLongitude());
        assertEquals(40.0, driver.getSpeedKmh());
        assertEquals(DriverStatus.AVAILABLE, driver.getStatus());
        assertTrue(driver.isAvailable());
    }

    @Test
    void acceptsDistanceAndQuantityBelowTheirLimits() {
        assertTrue(new MotorcycleDriver("Motorcycle", 0.0, 0.0).canDeliver(14.99, 9));
    }

    @Test
    void acceptsDistanceAndQuantityExactlyAtTheirLimits() {
        assertTrue(new MotorcycleDriver("Motorcycle", 0.0, 0.0).canDeliver(15.0, 10));
    }

    @Test
    void rejectsDistanceAboveItsLimit() {
        assertFalse(new MotorcycleDriver("Motorcycle", 0.0, 0.0).canDeliver(15.01, 10));
    }

    @Test
    void rejectsQuantityAboveItsLimit() {
        assertFalse(new MotorcycleDriver("Motorcycle", 0.0, 0.0).canDeliver(15.0, 11));
    }

    @Test
    void eachEligibilityConstraintIsEnforcedIndependently() {
        MotorcycleDriver driver = new MotorcycleDriver("Motorcycle", 0.0, 0.0);

        assertFalse(driver.canDeliver(14.0, 11));
        assertFalse(driver.canDeliver(16.0, 9));
    }

    @Test
    void nonFiniteDistanceIsIneligibleButNegativeInputsAreNotRejected() {
        MotorcycleDriver driver = new MotorcycleDriver("Motorcycle", 0.0, 0.0);

        assertFalse(driver.canDeliver(Double.NaN, 1));
        assertFalse(driver.canDeliver(Double.POSITIVE_INFINITY, 1));
        assertTrue(driver.canDeliver(-1.0, 1));
        assertTrue(driver.canDeliver(1.0, -1));
    }
}

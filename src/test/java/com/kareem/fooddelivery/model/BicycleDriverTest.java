package com.kareem.fooddelivery.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BicycleDriverTest {
    @Test
    void reportsSpeedAndInheritsDriverProperties() {
        BicycleDriver driver = new BicycleDriver("Bike", 32.1, 35.2);
        driver.setId(7L);

        assertEquals(7L, driver.getId());
        assertEquals("Bike", driver.getName());
        assertEquals(32.1, driver.getLatitude());
        assertEquals(35.2, driver.getLongitude());
        assertEquals(15.0, driver.getSpeedKmh());
        assertEquals(DriverStatus.AVAILABLE, driver.getStatus());
        assertTrue(driver.isAvailable());
    }

    @Test
    void acceptsDistanceAndQuantityBelowTheirLimits() {
        assertTrue(new BicycleDriver("Bike", 0.0, 0.0).canDeliver(4.99, 4));
    }

    @Test
    void acceptsDistanceAndQuantityExactlyAtTheirLimits() {
        assertTrue(new BicycleDriver("Bike", 0.0, 0.0).canDeliver(5.0, 5));
    }

    @Test
    void rejectsDistanceAboveItsLimit() {
        assertFalse(new BicycleDriver("Bike", 0.0, 0.0).canDeliver(5.01, 5));
    }

    @Test
    void rejectsQuantityAboveItsLimit() {
        assertFalse(new BicycleDriver("Bike", 0.0, 0.0).canDeliver(5.0, 6));
    }

    @Test
    void eachEligibilityConstraintIsEnforcedIndependently() {
        BicycleDriver driver = new BicycleDriver("Bike", 0.0, 0.0);

        assertFalse(driver.canDeliver(4.0, 6));
        assertFalse(driver.canDeliver(6.0, 4));
    }

    @Test
    void nonFiniteDistanceIsIneligibleButNegativeInputsAreNotRejected() {
        BicycleDriver driver = new BicycleDriver("Bike", 0.0, 0.0);

        assertFalse(driver.canDeliver(Double.NaN, 1));
        assertFalse(driver.canDeliver(Double.POSITIVE_INFINITY, 1));
        assertTrue(driver.canDeliver(-1.0, 1));
        assertTrue(driver.canDeliver(1.0, -1));
    }
}

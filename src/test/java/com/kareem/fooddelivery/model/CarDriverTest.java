package com.kareem.fooddelivery.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CarDriverTest {
    @Test
    void reportsSpeedAndInheritsDriverProperties() {
        CarDriver driver = new CarDriver("Car", 32.1, 35.2);
        driver.setId(9L);

        assertEquals(9L, driver.getId());
        assertEquals("Car", driver.getName());
        assertEquals(32.1, driver.getLatitude());
        assertEquals(35.2, driver.getLongitude());
        assertEquals(50.0, driver.getSpeedKmh());
        assertEquals(DriverStatus.AVAILABLE, driver.getStatus());
        assertTrue(driver.isAvailable());
    }

    @Test
    void acceptsDistanceAndQuantityBelowTheirLimits() {
        assertTrue(new CarDriver("Car", 0.0, 0.0).canDeliver(49.99, 29));
    }

    @Test
    void acceptsDistanceAndQuantityExactlyAtTheirLimits() {
        assertTrue(new CarDriver("Car", 0.0, 0.0).canDeliver(50.0, 30));
    }

    @Test
    void rejectsDistanceAboveItsLimit() {
        assertFalse(new CarDriver("Car", 0.0, 0.0).canDeliver(50.01, 30));
    }

    @Test
    void rejectsQuantityAboveItsLimit() {
        assertFalse(new CarDriver("Car", 0.0, 0.0).canDeliver(50.0, 31));
    }

    @Test
    void eachEligibilityConstraintIsEnforcedIndependently() {
        CarDriver driver = new CarDriver("Car", 0.0, 0.0);

        assertFalse(driver.canDeliver(49.0, 31));
        assertFalse(driver.canDeliver(51.0, 29));
    }

    @Test
    void nonFiniteDistanceIsIneligibleButNegativeInputsAreNotRejected() {
        CarDriver driver = new CarDriver("Car", 0.0, 0.0);

        assertFalse(driver.canDeliver(Double.NaN, 1));
        assertFalse(driver.canDeliver(Double.POSITIVE_INFINITY, 1));
        assertTrue(driver.canDeliver(-1.0, 1));
        assertTrue(driver.canDeliver(1.0, -1));
    }
}

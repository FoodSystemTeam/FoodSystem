package com.kareem.fooddelivery.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ElectricVehicleDriverTest {
    @Test
    void reportsSpeedAndInheritsDriverProperties() {
        ElectricVehicleDriver driver = new ElectricVehicleDriver("EV", 32.1, 35.2, 12.5);
        driver.setId(10L);

        assertEquals(10L, driver.getId());
        assertEquals("EV", driver.getName());
        assertEquals(32.1, driver.getLatitude());
        assertEquals(35.2, driver.getLongitude());
        assertEquals(45.0, driver.getSpeedKmh());
        assertEquals(12.5, driver.getBatteryRangeKm());
        assertEquals(DriverStatus.AVAILABLE, driver.getStatus());
        assertTrue(driver.isAvailable());
    }

    @Test
    void acceptsDistanceAndQuantityBelowTheirLimits() {
        assertTrue(new ElectricVehicleDriver("EV", 0.0, 0.0, 10.0).canDeliver(9.99, 19));
    }

    @Test
    void acceptsDistanceAndQuantityExactlyAtTheirLimits() {
        assertTrue(new ElectricVehicleDriver("EV", 0.0, 0.0, 10.0).canDeliver(10.0, 20));
    }

    @Test
    void rejectsDistanceAboveConfiguredBatteryRange() {
        assertFalse(new ElectricVehicleDriver("EV", 0.0, 0.0, 10.0).canDeliver(10.01, 20));
    }

    @Test
    void rejectsQuantityAboveItsLimit() {
        assertFalse(new ElectricVehicleDriver("EV", 0.0, 0.0, 10.0).canDeliver(10.0, 21));
    }

    @Test
    void eachEligibilityConstraintIsEnforcedIndependently() {
        ElectricVehicleDriver driver = new ElectricVehicleDriver("EV", 0.0, 0.0, 10.0);

        assertFalse(driver.canDeliver(9.0, 21));
        assertFalse(driver.canDeliver(11.0, 19));
    }

    @Test
    void batteryRangeSetterChangesDeliveryEligibility() {
        ElectricVehicleDriver driver = new ElectricVehicleDriver("EV", 0.0, 0.0, 5.0);

        assertFalse(driver.canDeliver(7.0, 1));
        driver.setBatteryRangeKm(7.0);

        assertEquals(7.0, driver.getBatteryRangeKm());
        assertTrue(driver.canDeliver(7.0, 1));
    }

    @Test
    void nonFiniteDistanceIsIneligibleButNegativeInputsAreNotRejected() {
        ElectricVehicleDriver driver = new ElectricVehicleDriver("EV", 0.0, 0.0, 10.0);

        assertFalse(driver.canDeliver(Double.NaN, 1));
        assertFalse(driver.canDeliver(Double.POSITIVE_INFINITY, 1));
        assertTrue(driver.canDeliver(-1.0, 1));
        assertTrue(driver.canDeliver(1.0, -1));
    }

    @Test
    void acceptsUnvalidatedBatteryRangeValuesAccordingToDirectComparison() {
        ElectricVehicleDriver negativeRange = new ElectricVehicleDriver("EV", 0.0, 0.0, -1.0);
        ElectricVehicleDriver nanRange = new ElectricVehicleDriver("EV", 0.0, 0.0, Double.NaN);
        ElectricVehicleDriver infiniteRange =
                new ElectricVehicleDriver("EV", 0.0, 0.0, Double.POSITIVE_INFINITY);

        assertEquals(-1.0, negativeRange.getBatteryRangeKm());
        assertFalse(negativeRange.canDeliver(0.0, 1));
        assertTrue(nanRange.getBatteryRangeKm() != nanRange.getBatteryRangeKm());
        assertFalse(nanRange.canDeliver(1.0, 1));
        assertEquals(Double.POSITIVE_INFINITY, infiniteRange.getBatteryRangeKm());
        assertTrue(infiniteRange.canDeliver(1000.0, 1));
    }
}

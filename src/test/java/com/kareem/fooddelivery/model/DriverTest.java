package com.kareem.fooddelivery.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DriverTest {
    @Test
    void newDriverStartsAvailableAndExposesItsIdentityAndProperties() {
        Driver driver = new Driver("Ahmad", 32.2215, 35.2548, 10.0);
        driver.setId(7L);

        assertEquals(7L, driver.getId());
        assertEquals("Ahmad", driver.getName());
        assertEquals(32.2215, driver.getLatitude());
        assertEquals(35.2548, driver.getLongitude());
        assertEquals(10.0, driver.getSpeedKmh());
        assertEquals(DriverStatus.AVAILABLE, driver.getStatus());
        assertTrue(driver.isAvailable());
    }

    @Test
    void availabilityReflectsStatusChanges() {
        Driver driver = new Driver("Layla", 32.2301, 35.2544, 60.0);

        driver.setStatus(DriverStatus.BUSY);
        assertEquals(DriverStatus.BUSY, driver.getStatus());
        assertFalse(driver.isAvailable());

        driver.setStatus(DriverStatus.AVAILABLE);
        assertEquals(DriverStatus.AVAILABLE, driver.getStatus());
        assertTrue(driver.isAvailable());
    }

    @Test
    void setLocationUpdatesBothCoordinates() {
        Driver driver = new Driver("Omar", 32.0, 35.0, 40.0);

        driver.setLocation(31.95, 35.21);

        assertEquals(31.95, driver.getLatitude());
        assertEquals(35.21, driver.getLongitude());
    }

    @Test
    void unrestrictedBaseDriverCanDeliverLongTripsAndLargeOrders() {
        Driver driver = new Driver("General Driver", 0.0, 0.0, 40.0);

        assertTrue(driver.canDeliver(1000.0, 100));
    }
}

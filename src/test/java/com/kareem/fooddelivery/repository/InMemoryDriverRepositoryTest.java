package com.kareem.fooddelivery.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kareem.fooddelivery.model.Driver;
import com.kareem.fooddelivery.model.DriverStatus;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class InMemoryDriverRepositoryTest {
    @Test
    void saveAssignsIdAndAllowsDriverRetrieval() {
        InMemoryDriverRepository repository = new InMemoryDriverRepository();
        Driver driver = new Driver("Ahmad", 32.2215, 35.2548, 10.0);

        Driver saved = repository.save(driver);

        assertSame(driver, saved);
        assertNotNull(saved.getId());
        assertEquals(1L, saved.getId());
        assertSame(driver, repository.findById(saved.getId()).orElse(null));
        assertEquals(Collections.singletonList(driver), repository.findAll());
    }

    @Test
    void findAvailableReturnsOnlyAvailableDriversFromMixedStatuses() {
        InMemoryDriverRepository repository = new InMemoryDriverRepository();
        Driver firstAvailable = repository.save(new Driver("Ahmad", 32.0, 35.0, 10.0));
        Driver busy = new Driver("Omar", 32.1, 35.1, 40.0);
        busy.setStatus(DriverStatus.BUSY);
        repository.save(busy);
        Driver secondAvailable = repository.save(new Driver("Layla", 32.2, 35.2, 60.0));

        Set<Driver> available = new HashSet<>(repository.findAvailable());

        assertEquals(2, available.size());
        assertTrue(available.containsAll(Arrays.asList(firstAvailable, secondAvailable)));
        assertFalse(available.contains(busy));
    }

    @Test
    void findAvailableReturnsEmptyWhenRepositoryHasNoDrivers() {
        InMemoryDriverRepository repository = new InMemoryDriverRepository();

        assertTrue(repository.findAvailable().isEmpty());
    }

    @Test
    void savingStatusChangesUpdatesDriverAndAvailabilityResults() {
        InMemoryDriverRepository repository = new InMemoryDriverRepository();
        Driver driver = repository.save(new Driver("Sara", 32.0, 35.0, 45.0));

        driver.setStatus(DriverStatus.BUSY);
        repository.save(driver);

        assertEquals(DriverStatus.BUSY, repository.findById(driver.getId()).get().getStatus());
        assertTrue(repository.findAvailable().isEmpty());
        assertEquals(1, repository.findAll().size());

        driver.setStatus(DriverStatus.AVAILABLE);
        repository.save(driver);

        assertEquals(Collections.singletonList(driver), repository.findAvailable());
        assertEquals(1, repository.findAll().size());
    }
}

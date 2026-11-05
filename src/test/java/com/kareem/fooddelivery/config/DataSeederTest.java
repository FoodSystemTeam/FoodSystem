package com.kareem.fooddelivery.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kareem.fooddelivery.model.BicycleDriver;
import com.kareem.fooddelivery.model.CarDriver;
import com.kareem.fooddelivery.model.Driver;
import com.kareem.fooddelivery.model.DriverStatus;
import com.kareem.fooddelivery.model.ElectricVehicleDriver;
import com.kareem.fooddelivery.model.MotorcycleDriver;
import com.kareem.fooddelivery.repository.InMemoryDriverRepository;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DataSeederTest {
    private InMemoryDriverRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryDriverRepository();
        DataSeeder.seedDrivers(repository);
    }

    @Test
    void seedsFourDriversWithExpectedSubtypesAndSequentialIds() {
        List<Driver> drivers = repository.findAll();

        assertEquals(4, drivers.size());
        assertInstanceOf(BicycleDriver.class, repository.findById(1L).orElse(null));
        assertInstanceOf(MotorcycleDriver.class, repository.findById(2L).orElse(null));
        assertInstanceOf(CarDriver.class, repository.findById(3L).orElse(null));
        assertInstanceOf(ElectricVehicleDriver.class, repository.findById(4L).orElse(null));
        assertEquals(Arrays.asList(1L, 2L, 3L, 4L),
                drivers.stream().map(Driver::getId).collect(Collectors.toList()));
    }

    @Test
    void seededDriversHaveExpectedNamesSpeedsAndLocations() {
        Driver bicycle = repository.findById(1L).orElseThrow(
                () -> new AssertionError("Bicycle driver was not persisted"));
        Driver motorcycle = repository.findById(2L).orElseThrow(
                () -> new AssertionError("Motorcycle driver was not persisted"));
        Driver car = repository.findById(3L).orElseThrow(
                () -> new AssertionError("Car driver was not persisted"));
        ElectricVehicleDriver electricVehicle = (ElectricVehicleDriver) repository.findById(4L)
                .orElseThrow(() -> new AssertionError("Electric vehicle driver was not persisted"));

        assertDriver(bicycle, "Ahmad", 15.0, 32.2215, 35.2548);
        assertDriver(motorcycle, "Layla", 40.0, 32.2301, 35.2544);
        assertDriver(car, "Omar", 50.0, 32.2212, 35.2545);
        assertDriver(electricVehicle, "Sara", 45.0, 32.2260, 35.2600);
        assertEquals(3.0, electricVehicle.getBatteryRangeKm());
    }

    @Test
    void seededDriverAvailabilityMatchesSeedConfiguration() {
        Driver bicycle = repository.findById(1L).orElseThrow(
                () -> new AssertionError("Bicycle driver was not persisted"));
        Driver motorcycle = repository.findById(2L).orElseThrow(
                () -> new AssertionError("Motorcycle driver was not persisted"));
        Driver car = repository.findById(3L).orElseThrow(
                () -> new AssertionError("Car driver was not persisted"));
        Driver electricVehicle = repository.findById(4L).orElseThrow(
                () -> new AssertionError("Electric vehicle driver was not persisted"));

        assertEquals(DriverStatus.AVAILABLE, bicycle.getStatus());
        assertEquals(DriverStatus.AVAILABLE, motorcycle.getStatus());
        assertEquals(DriverStatus.BUSY, car.getStatus());
        assertEquals(DriverStatus.AVAILABLE, electricVehicle.getStatus());
        assertTrue(bicycle.isAvailable());
        assertTrue(motorcycle.isAvailable());
        assertFalse(car.isAvailable());
        assertTrue(electricVehicle.isAvailable());
    }

    @Test
    void repositoryRetrievalAndAvailableFilterReturnExpectedSeededDrivers() {
        List<Driver> available = repository.findAvailable();

        assertEquals(3, available.size());
        assertTrue(available.contains(repository.findById(1L).orElse(null)));
        assertTrue(available.contains(repository.findById(2L).orElse(null)));
        assertFalse(available.contains(repository.findById(3L).orElse(null)));
        assertTrue(available.contains(repository.findById(4L).orElse(null)));
        assertSame(repository.findById(3L).orElse(null), repository.findAll().get(2));
    }

    @Test
    void allSeededDriverIdsAreUnique() {
        List<Driver> drivers = repository.findAll();
        Set<Long> uniqueIds = drivers.stream().map(Driver::getId).collect(Collectors.toSet());

        assertEquals(drivers.size(), uniqueIds.size());
        assertEquals(new HashSet<Long>(Arrays.asList(1L, 2L, 3L, 4L)), uniqueIds);
    }

    private static void assertDriver(Driver driver, String name, double speed,
                                     double latitude, double longitude) {
        assertEquals(name, driver.getName());
        assertEquals(speed, driver.getSpeedKmh());
        assertEquals(latitude, driver.getLatitude());
        assertEquals(longitude, driver.getLongitude());
    }
}

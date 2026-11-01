package com.kareem.fooddelivery.strategy.driver;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Driver;
import com.kareem.fooddelivery.model.Restaurant;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class NearestDriverStrategyTest {
    private final NearestDriverStrategy strategy = new NearestDriverStrategy();
    private final Restaurant restaurant = restaurantAt(0.0, 0.0);
    private final Address deliveryAddress = new Address("Delivery St", "Test City", 0.01, 0.01);

    @Test
    void selectsDriverWithShortestDistanceToRestaurant() {
        Driver farther = driverAt("Farther", 0.0, 0.02);
        Driver closest = driverAt("Closest", 0.0, 0.001);
        Driver middle = driverAt("Middle", 0.0, 0.01);

        Optional<Driver> selected = strategy.select(
                Arrays.asList(farther, closest, middle), restaurant, deliveryAddress);

        assertTrue(selected.isPresent());
        assertSame(closest, selected.get());
    }

    @Test
    void selectsOnlyCandidate() {
        Driver only = driverAt("Only", 0.0, 0.5);

        assertSame(only, strategy.select(Collections.singletonList(only), restaurant, deliveryAddress).get());
    }

    @Test
    void returnsEmptyForNoCandidates() {
        assertFalse(strategy.select(
                Collections.<Driver>emptyList(), restaurant, deliveryAddress).isPresent());
    }

    @Test
    void selectsClosestDriverRegardlessOfCandidateOrderingWhenDistancesDiffer() {
        Driver farther = driverAt("Farther", 0.0, 0.02);
        Driver closest = driverAt("Closest", 0.0, 0.001);

        assertSame(closest, strategy.select(Arrays.asList(farther, closest), restaurant, deliveryAddress).get());
        assertSame(closest, strategy.select(Arrays.asList(closest, farther), restaurant, deliveryAddress).get());
    }

    private static Driver driverAt(String name, double latitude, double longitude) {
        return new Driver(name, latitude, longitude, 30.0);
    }

    private static Restaurant restaurantAt(double latitude, double longitude) {
        return new Restaurant("Test Restaurant", true, latitude, longitude, 5.0, BigDecimal.ZERO);
    }
}

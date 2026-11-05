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
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class FastestDriverStrategyTest {
    private final FastestDriverStrategy strategy = new FastestDriverStrategy();

    @Test
    void selectsDriverWithShortestPickupAndDeliveryTime() {
        Restaurant restaurant = restaurantAt(0.0, 0.0);
        Address delivery = addressAt(0.0, 0.01);
        Driver closeAndSlow = new Driver("Close and slow", 0.0, 0.001, 1.0);
        Driver fartherAndFast = new Driver("Farther and fast", 0.0, 0.01, 2.0);

        Optional<Driver> selected = strategy.select(
                Arrays.asList(closeAndSlow, fartherAndFast), restaurant, delivery);

        assertTrue(selected.isPresent());
        assertSame(fartherAndFast, selected.get());
    }

    @Test
    void accountsForPickupDistanceInEstimatedTime() {
        Restaurant restaurant = restaurantAt(0.0, 0.0);
        Address delivery = addressAt(0.0, 0.02);
        Driver nearPickupSlow = new Driver("Near pickup slow", 0.0, 0.001, 1.0);
        Driver farPickupFast = new Driver("Far pickup fast", 0.0, 0.01, 2.0);

        Optional<Driver> selected = strategy.select(
                Arrays.asList(nearPickupSlow, farPickupFast), restaurant, delivery);

        assertSame(farPickupFast, selected.get());
    }

    @Test
    void accountsForDeliveryDistanceSharedByCandidates() {
        Restaurant restaurant = restaurantAt(0.0, 0.0);
        Address nearbyDelivery = addressAt(0.0, 0.001);
        Driver fast = new Driver("Fast", 0.0, 0.005, 10.0);
        Driver slow = new Driver("Slow", 0.0, 0.005, 2.0);

        Optional<Driver> selected = strategy.select(Arrays.asList(slow, fast), restaurant, nearbyDelivery);

        assertSame(fast, selected.get());
    }

    @Test
    void selectsOnlyCandidate() {
        Driver only = new Driver("Only", 0.0, 0.5, 25.0);

        assertSame(only, strategy.select(Collections.singletonList(only),
                restaurantAt(0.0, 0.0), addressAt(0.0, 0.01)).get());
    }

    @Test
    void returnsEmptyForNoCandidates() {
        assertFalse(strategy.select(Collections.<Driver>emptyList(),
                restaurantAt(0.0, 0.0), addressAt(0.0, 0.01)).isPresent());
    }

    @Test
    void prefersValidSpeedOverZeroOrNegativeSpeed() {
        Restaurant restaurant = restaurantAt(0.0, 0.0);
        Address delivery = addressAt(0.0, 0.01);
        Driver zeroSpeed = new Driver("Zero speed", 0.0, 0.001, 0.0);
        Driver negativeSpeed = new Driver("Negative speed", 0.0, 0.002, -5.0);
        Driver validSpeed = new Driver("Valid speed", 0.0, 0.02, 10.0);

        Optional<Driver> selected = strategy.select(
                Arrays.asList(zeroSpeed, negativeSpeed, validSpeed), restaurant, delivery);

        assertSame(validSpeed, selected.get());
    }

    @Test
    void returnsAnInvalidSpeedDriverWhenAllCandidateSpeedsAreInvalid() {
        Restaurant restaurant = restaurantAt(0.0, 0.0);
        Address delivery = addressAt(0.0, 0.01);
        Driver zeroSpeed = new Driver("Zero speed", 0.0, 0.001, 0.0);
        Driver negativeSpeed = new Driver("Negative speed", 0.0, 0.002, -5.0);
        List<Driver> candidates = Arrays.asList(zeroSpeed, negativeSpeed);

        Optional<Driver> selected = strategy.select(candidates, restaurant, delivery);

        assertTrue(selected.isPresent());
        assertTrue(candidates.contains(selected.get()));
        assertTrue(selected.get().getSpeedKmh() <= 0.0);
    }

    private static Restaurant restaurantAt(double latitude, double longitude) {
        return new Restaurant("Test Restaurant", true, latitude, longitude, 5.0, BigDecimal.ZERO);
    }

    private static Address addressAt(double latitude, double longitude) {
        return new Address("Delivery St", "Test City", latitude, longitude);
    }
}

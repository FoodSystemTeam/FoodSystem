package com.kareem.fooddelivery.strategy.driver;

import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Driver;
import com.kareem.fooddelivery.model.Restaurant;
import java.util.List;
import java.util.Optional;

/** Strategy pattern: how to pick one driver from the already-eligible ones. */
public interface DriverSelectionStrategy {
    /**
     * Selects a driver from the candidates already deemed eligible by the caller.
     *
     * @param eligibleDrivers available drivers eligible for the delivery
     * @param restaurant restaurant from which the order will be collected
     * @param deliveryAddress destination of the order
     * @return selected driver, or empty when no candidate is selected
     */
    Optional<Driver> select(List<Driver> eligibleDrivers, Restaurant restaurant, Address deliveryAddress);
}

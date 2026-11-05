package com.kareem.fooddelivery.strategy.driver;

import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Driver;
import com.kareem.fooddelivery.model.Restaurant;
import java.util.List;
import java.util.Optional;

/** Strategy pattern: how to pick one driver from the already-eligible ones. */
public interface DriverSelectionStrategy {
    Optional<Driver> select(List<Driver> eligibleDrivers, Restaurant restaurant, Address deliveryAddress);
}

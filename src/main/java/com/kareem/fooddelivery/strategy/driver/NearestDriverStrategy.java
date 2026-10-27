package com.kareem.fooddelivery.strategy.driver;

import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Driver;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.util.DistanceCalculator;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Picks the driver closest to the restaurant. */
public class NearestDriverStrategy implements DriverSelectionStrategy {
    @Override
    public Optional<Driver> select(List<Driver> eligibleDrivers, Restaurant restaurant, Address deliveryAddress) {
        return eligibleDrivers.stream().min(Comparator.comparingDouble((Driver d) ->
                DistanceCalculator.distanceKm(d.getLatitude(), d.getLongitude(),
                        restaurant.getLatitude(), restaurant.getLongitude())));
    }
}

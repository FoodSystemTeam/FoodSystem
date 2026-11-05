package com.kareem.fooddelivery.strategy.driver;

import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Driver;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.util.DistanceCalculator;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Picks the driver with the lowest estimated time: (pickup + delivery distance) / speed. */
public class FastestDriverStrategy implements DriverSelectionStrategy {
    @Override
    public Optional<Driver> select(List<Driver> eligibleDrivers, Restaurant restaurant, Address deliveryAddress) {
        double deliveryKm = DistanceCalculator.distanceKm(
                restaurant.getLatitude(), restaurant.getLongitude(),
                deliveryAddress.getLatitude(), deliveryAddress.getLongitude());
        return eligibleDrivers.stream().min(Comparator.comparingDouble((Driver d) -> {
            double pickupKm = DistanceCalculator.distanceKm(d.getLatitude(), d.getLongitude(),
                    restaurant.getLatitude(), restaurant.getLongitude());
            return d.getSpeedKmh() <= 0 ? Double.MAX_VALUE : (pickupKm + deliveryKm) / d.getSpeedKmh();
        }));
    }
}

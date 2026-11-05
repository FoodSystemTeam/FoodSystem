package com.kareem.fooddelivery.model;

/** Medium-distance deliveries. */
public class MotorcycleDriver extends Driver {
    public static final double MAX_TRIP_KM = 15.0;
    public static final int MAX_ITEMS = 10;

    public MotorcycleDriver(String name, double latitude, double longitude) {
        super(name, latitude, longitude, 40.0);
    }

    @Override
    public boolean canDeliver(double tripDistanceKm, int itemCount) {
        return tripDistanceKm <= MAX_TRIP_KM && itemCount <= MAX_ITEMS;
    }
}

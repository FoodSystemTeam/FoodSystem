package com.kareem.fooddelivery.model;

/** Medium-distance deliveries. */
public class MotorcycleDriver extends Driver {
    private static final double SPEED_KMH = 40.0;
    public static final double MAX_TRIP_KM = 15.0;
    public static final int MAX_ITEMS = 10;

    public MotorcycleDriver(String name, double latitude, double longitude) {
        super(name, latitude, longitude, SPEED_KMH);
    }

    @Override
    public boolean canDeliver(double tripDistanceKm, int itemCount) {
        return withinLimits(tripDistanceKm, itemCount, MAX_TRIP_KM, MAX_ITEMS);
    }
}

package com.kareem.fooddelivery.model;

/** Limited distance and small orders. */
public class BicycleDriver extends Driver {
    private static final double SPEED_KMH = 15.0;
    public static final double MAX_TRIP_KM = 5.0;
    public static final int MAX_ITEMS = 5;

    public BicycleDriver(String name, double latitude, double longitude) {
        super(name, latitude, longitude, SPEED_KMH);
    }

    @Override
    public boolean canDeliver(double tripDistanceKm, int itemCount) {
        return withinLimits(tripDistanceKm, itemCount, MAX_TRIP_KM, MAX_ITEMS);
    }
}

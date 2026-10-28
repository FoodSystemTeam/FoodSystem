package com.kareem.fooddelivery.model;

/** Limited distance and small orders. */
public class BicycleDriver extends Driver {
    public static final double MAX_TRIP_KM = 5.0;
    public static final int MAX_ITEMS = 5;

    public BicycleDriver(String name, double latitude, double longitude) {
        super(name, latitude, longitude, 15.0);
    }

    @Override
    public boolean canDeliver(double tripDistanceKm, int itemCount) {
        return tripDistanceKm <= MAX_TRIP_KM && itemCount <= MAX_ITEMS;
    }
}

package com.kareem.fooddelivery.model;

/** Supports larger orders and long distances. */
public class CarDriver extends Driver {
    private static final double SPEED_KMH = 50.0;
    public static final double MAX_TRIP_KM = 50.0;
    public static final int MAX_ITEMS = 30;

    public CarDriver(String name, double latitude, double longitude) {
        super(name, latitude, longitude, SPEED_KMH);
    }

    @Override
    public boolean canDeliver(double tripDistanceKm, int itemCount) {
        return withinLimits(tripDistanceKm, itemCount, MAX_TRIP_KM, MAX_ITEMS);
    }
}

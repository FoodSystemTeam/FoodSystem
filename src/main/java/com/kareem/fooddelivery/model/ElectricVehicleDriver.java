package com.kareem.fooddelivery.model;

/** The trip must fit inside the remaining battery range. */
public class ElectricVehicleDriver extends Driver {
    public static final int MAX_ITEMS = 20;
    private double batteryRangeKm;

    public ElectricVehicleDriver(String name, double latitude, double longitude, double batteryRangeKm) {
        super(name, latitude, longitude, 45.0);
        this.batteryRangeKm = batteryRangeKm;
    }

    public double getBatteryRangeKm() { return batteryRangeKm; }
    public void setBatteryRangeKm(double batteryRangeKm) { this.batteryRangeKm = batteryRangeKm; }

    @Override
    public boolean canDeliver(double tripDistanceKm, int itemCount) {
        return tripDistanceKm <= batteryRangeKm && itemCount <= MAX_ITEMS;
    }
}

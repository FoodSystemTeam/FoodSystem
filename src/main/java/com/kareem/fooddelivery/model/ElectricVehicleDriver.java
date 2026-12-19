package com.kareem.fooddelivery.model;

/** The trip must fit inside the remaining battery range. */
public class ElectricVehicleDriver extends Driver {
    /** Maximum item quantity supported by this electric vehicle. */
    public static final int MAX_ITEMS = 20;
    private double batteryRangeKm;

    /**
     * Creates an electric-vehicle driver with the specified remaining range.
     *
     * @param name driver's display name
     * @param latitude current latitude in decimal degrees
     * @param longitude current longitude in decimal degrees
     * @param batteryRangeKm remaining battery range in kilometres
     */
    public ElectricVehicleDriver(String name, double latitude, double longitude, double batteryRangeKm) {
        super(name, latitude, longitude, 45.0);
        this.batteryRangeKm = batteryRangeKm;
    }

    /** Returns the remaining battery range in kilometres.
     * @return remaining range
     */
    public double getBatteryRangeKm() { return batteryRangeKm; }
    /** Updates the remaining battery range.
     * @param batteryRangeKm updated remaining range in kilometres
     */
    public void setBatteryRangeKm(double batteryRangeKm) { this.batteryRangeKm = batteryRangeKm; }

    /**
     * Checks whether the trip fits within the remaining battery range and item limit.
     *
     * @param tripDistanceKm total trip distance in kilometres
     * @param itemCount total quantity of items
     * @return {@code true} if both vehicle limits are met
     */
    @Override
    public boolean canDeliver(double tripDistanceKm, int itemCount) {
        return tripDistanceKm <= batteryRangeKm && itemCount <= MAX_ITEMS;
    }
}

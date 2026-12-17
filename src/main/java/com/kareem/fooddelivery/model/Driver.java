package com.kareem.fooddelivery.model;

public class Driver implements Identifiable {
    private Long id;
    private final String name;
    private DriverStatus status = DriverStatus.AVAILABLE;
    private double latitude;
    private double longitude;
    private final double speedKmh;

    public Driver(String name, double latitude, double longitude, double speedKmh) {
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
        this.speedKmh = speedKmh;
    }

    /**
     * Vehicle rules hook. A plain Driver has no restrictions;
     * Sprint 5 subclasses override this (bicycle, motorcycle, car, EV).
     *
     * @param tripDistanceKm driver -> restaurant -> customer distance
     * @param itemCount      total quantity of items in the order
     */
    public boolean canDeliver(double tripDistanceKm, int itemCount) {
        return true;
    }

    /** Shared upper-bound policy used by the restricted vehicle types. */
    protected boolean withinLimits(double tripDistanceKm, int itemCount,
                                   double maxTripKm, int maxItems) {
        return tripDistanceKm <= maxTripKm && itemCount <= maxItems;
    }

    public boolean isAvailable() { return status == DriverStatus.AVAILABLE; }

    @Override public Long getId() { return id; }
    @Override public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public DriverStatus getStatus() { return status; }
    public void setStatus(DriverStatus status) { this.status = status; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public void setLocation(double latitude, double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }
    public double getSpeedKmh() { return speedKmh; }
}

package com.kareem.fooddelivery.model;

import java.math.BigDecimal;

public class Restaurant implements Identifiable {
    private Long id;
    private final String name;
    private boolean open;
    private final double latitude;
    private final double longitude;
    private final double deliveryRadiusKm;
    private final BigDecimal minOrderValue;
    private final Long managerId;

    public Restaurant(String name, boolean open, double latitude, double longitude,
                      double deliveryRadiusKm, BigDecimal minOrderValue) {
        this(name, open, latitude, longitude, deliveryRadiusKm, minOrderValue, null);
    }

    public Restaurant(String name, boolean open, double latitude, double longitude,
                      double deliveryRadiusKm, BigDecimal minOrderValue, Long managerId) {
        this.name = name;
        this.open = open;
        this.latitude = latitude;
        this.longitude = longitude;
        this.deliveryRadiusKm = deliveryRadiusKm;
        this.minOrderValue = minOrderValue;
        this.managerId = managerId;
    }

    @Override public Long getId() { return id; }
    @Override public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public boolean isOpen() { return open; }
    public void setOpen(boolean open) { this.open = open; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public double getDeliveryRadiusKm() { return deliveryRadiusKm; }
    public BigDecimal getMinOrderValue() { return minOrderValue; }
    public Long getManagerId() { return managerId; }
}

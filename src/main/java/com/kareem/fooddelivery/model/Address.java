package com.kareem.fooddelivery.model;

public class Address {
    private final String street;
    private final String city;
    private final double latitude;
    private final double longitude;

    public Address(String street, String city, double latitude, double longitude) {
        this.street = street;
        this.city = city;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public String getStreet() { return street; }
    public String getCity() { return city; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
}

package com.kareem.fooddelivery.model;

/** Immutable street, city, and geographic coordinates for a delivery destination. */
public class Address {
    private final String street;
    private final String city;
    private final double latitude;
    private final double longitude;

    /**
     * Creates a delivery address.
     *
     * @param street street address
     * @param city city name
     * @param latitude latitude in decimal degrees
     * @param longitude longitude in decimal degrees
     */
    public Address(String street, String city, double latitude, double longitude) {
        this.street = street;
        this.city = city;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    /** Returns the street address.
     * @return street address
     */
    public String getStreet() { return street; }
    /** Returns the city name.
     * @return city name
     */
    public String getCity() { return city; }
    /** Returns the latitude in decimal degrees.
     * @return latitude in decimal degrees
     */
    public double getLatitude() { return latitude; }
    /** Returns the longitude in decimal degrees.
     * @return longitude in decimal degrees
     */
    public double getLongitude() { return longitude; }
}

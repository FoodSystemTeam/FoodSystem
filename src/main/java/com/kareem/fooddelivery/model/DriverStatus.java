package com.kareem.fooddelivery.model;

/** Availability state used when assigning delivery drivers. */
public enum DriverStatus {
    /** Driver is available to receive an assignment. */
    AVAILABLE,
    /** Driver is currently assigned to a delivery. */
    BUSY
}

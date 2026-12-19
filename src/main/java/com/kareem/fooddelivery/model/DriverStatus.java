package com.kareem.fooddelivery.model;

/** Availability state used when assigning delivery drivers. */
public enum DriverStatus {
    /** Driver is available to receive an assignment. */
    /** Driver is currently assigned to a delivery. */
    AVAILABLE, BUSY
}

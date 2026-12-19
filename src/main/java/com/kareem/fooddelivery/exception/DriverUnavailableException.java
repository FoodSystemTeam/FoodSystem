package com.kareem.fooddelivery.exception;

/** The chosen driver is busy or cannot handle this delivery. */
public class DriverUnavailableException extends RuntimeException {
    /**
     * Creates a driver-availability failure with a detail message.
     *
     * @param message explanation of why the driver cannot be assigned
     */
    public DriverUnavailableException(String message) { super(message); }
}

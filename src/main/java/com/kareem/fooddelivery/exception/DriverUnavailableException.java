package com.kareem.fooddelivery.exception;

/** The chosen driver is busy or cannot handle this delivery. */
public class DriverUnavailableException extends RuntimeException {
    public DriverUnavailableException(String message) { super(message); }
}

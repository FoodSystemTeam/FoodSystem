package com.kareem.fooddelivery.exception;

/** Thrown when no eligible driver can be selected for an order. */
public class NoDriverAvailableException extends RuntimeException {
    /**
     * Creates a driver-selection failure with a detail message.
     *
     * @param message explanation of why no driver could be assigned
     */
    public NoDriverAvailableException(String message) { super(message); }
}

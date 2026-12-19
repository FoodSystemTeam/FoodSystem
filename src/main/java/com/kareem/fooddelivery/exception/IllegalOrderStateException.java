package com.kareem.fooddelivery.exception;

/** Thrown when an operation is not permitted for an order's current lifecycle state. */
public class IllegalOrderStateException extends RuntimeException {
    /**
     * Creates an order-state failure with a detail message.
     *
     * @param message explanation of the invalid state operation
     */
    public IllegalOrderStateException(String message) { super(message); }
}

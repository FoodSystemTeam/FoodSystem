package com.kareem.fooddelivery.exception;

/** Empty order, bad quantity, unavailable item, closed restaurant. */
public class InvalidOrderException extends RuntimeException {
    /**
     * Creates an order-validation failure with a detail message.
     *
     * @param message explanation of the invalid order
     */
    public InvalidOrderException(String message) { super(message); }
}

package com.kareem.fooddelivery.exception;

/** Thrown when a payment cannot be completed or is invalid for its order. */
public class InvalidPaymentException extends RuntimeException {
    /**
     * Creates a payment failure with a detail message.
     *
     * @param message explanation of the payment failure
     */
    public InvalidPaymentException(String message) { super(message); }
}

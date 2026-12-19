package com.kareem.fooddelivery.exception;

/** Thrown when a requested entity cannot be found. */
public class NotFoundException extends RuntimeException {
    /**
     * Creates a not-found failure with a detail message.
     *
     * @param message identifies the missing entity or resource
     */
    public NotFoundException(String message) { super(message); }
}

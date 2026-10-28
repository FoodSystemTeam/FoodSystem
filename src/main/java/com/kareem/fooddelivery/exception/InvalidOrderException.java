package com.kareem.fooddelivery.exception;

/** Empty order, bad quantity, unavailable item, closed restaurant. */
public class InvalidOrderException extends RuntimeException {
    public InvalidOrderException(String message) { super(message); }
}

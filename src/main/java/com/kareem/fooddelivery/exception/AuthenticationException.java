package com.kareem.fooddelivery.exception;

/** Thrown when supplied credentials cannot authenticate a user. */
public class AuthenticationException extends RuntimeException {
    /**
     * Creates an authentication failure with a detail message.
     *
     * @param message explanation of the authentication failure
     */
    public AuthenticationException(String message) { super(message); }
}

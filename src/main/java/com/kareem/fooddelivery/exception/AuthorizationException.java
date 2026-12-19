package com.kareem.fooddelivery.exception;

/** Thrown when a user attempts an operation outside their authorization role. */
public class AuthorizationException extends SecurityException {
    /**
     * Creates an authorization failure with a detail message.
     *
     * @param message explanation of the authorization failure
     */
    public AuthorizationException(String message) { super(message); }
}
package com.kareem.fooddelivery.exception;

/** Outside zone, below minimum, invalid address. */
public class DeliveryPolicyException extends RuntimeException {
    public DeliveryPolicyException(String message) { super(message); }
}

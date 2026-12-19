package com.kareem.fooddelivery.exception;

/** Outside zone, below minimum, invalid address. */
public class DeliveryPolicyException extends RuntimeException {
    /**
     * Creates a delivery-policy failure with a detail message.
     *
     * @param message explanation of the policy violation
     */
    public DeliveryPolicyException(String message) { super(message); }
}

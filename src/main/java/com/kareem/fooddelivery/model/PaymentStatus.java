package com.kareem.fooddelivery.model;

/** Outcome of a payment attempt. */
public enum PaymentStatus {
    /** Payment was accepted. */
    PAID,
    /** Payment attempt was not accepted. */
    FAILED
}

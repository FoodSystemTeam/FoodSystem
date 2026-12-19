package com.kareem.fooddelivery.model;

/** Supported order fulfilment types. */
public enum OrderType {
    /** Standard order with no order-type delivery surcharge. */
    STANDARD,
    /** Priority order with an additional express delivery fee. */
    EXPRESS,
    /** Order requested for a future delivery time. */
    SCHEDULED
}

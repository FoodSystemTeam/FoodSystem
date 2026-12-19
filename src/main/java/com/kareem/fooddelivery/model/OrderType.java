package com.kareem.fooddelivery.model;

/** Supported order fulfilment types. */
public enum OrderType {
    /** Standard order with no order-type delivery surcharge. */
    /** Priority order with an additional express delivery fee. */
    /** Order requested for a future delivery time. */
    STANDARD, EXPRESS, SCHEDULED
}

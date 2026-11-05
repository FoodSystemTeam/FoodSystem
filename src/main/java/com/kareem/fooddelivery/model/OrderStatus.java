package com.kareem.fooddelivery.model;

/** Sprint 4 will add transition rules here. */
public enum OrderStatus {
    PENDING, CONFIRMED, PREPARING, READY, OUT_FOR_DELIVERY, DELIVERED, CANCELLED;

    /** Cancellable only before preparation starts. */
    public boolean isCancellable() {
        return this == PENDING || this == CONFIRMED;
    }
}

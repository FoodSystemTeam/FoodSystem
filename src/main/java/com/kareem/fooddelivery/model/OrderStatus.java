package com.kareem.fooddelivery.model;

/** Lifecycle: PENDING -> CONFIRMED -> PREPARING -> READY -> OUT_FOR_DELIVERY -> DELIVERED. */
public enum OrderStatus {
    PENDING, CONFIRMED, PREPARING, READY, OUT_FOR_DELIVERY, DELIVERED, CANCELLED;

    /** Cancellable only before preparation starts. */
    public boolean isCancellable() {
        return this == PENDING || this == CONFIRMED;
    }

    /** DELIVERED and CANCELLED orders can never change again. */
    public boolean isFinal() {
        return this == DELIVERED || this == CANCELLED;
    }

    public boolean canTransitionTo(OrderStatus next) {
        switch (this) {
            case PENDING:          return next == CONFIRMED || next == CANCELLED;
            case CONFIRMED:        return next == PREPARING || next == CANCELLED;
            case PREPARING:        return next == READY;
            case READY:            return next == OUT_FOR_DELIVERY;
            case OUT_FOR_DELIVERY: return next == DELIVERED;
            default:               return false;
        }
    }
}

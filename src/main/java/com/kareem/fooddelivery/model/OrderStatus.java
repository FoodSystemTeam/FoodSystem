package com.kareem.fooddelivery.model;

/** Lifecycle: PENDING -> CONFIRMED -> PREPARING -> READY -> OUT_FOR_DELIVERY -> DELIVERED. */
public enum OrderStatus {
    /** Order has been placed but not yet confirmed. */
    PENDING,
    /** Restaurant has confirmed the order. */
    CONFIRMED,
    /** Restaurant is preparing the order. */
    PREPARING,
    /** Order is ready for delivery pickup. */
    READY,
    /** Driver is carrying the order to the customer. */
    OUT_FOR_DELIVERY,
    /** Order has reached the customer. */
    DELIVERED,
    /** Order has been cancelled. */
    CANCELLED;

    /** Cancellable only before preparation starts. */
    public boolean isCancellable() {
        return this == PENDING || this == CONFIRMED;
    }

    /** DELIVERED and CANCELLED orders can never change again. */
    public boolean isFinal() {
        return this == DELIVERED || this == CANCELLED;
    }

    /**
     * Checks whether this status may transition directly to another status.
     *
     * @param next proposed next status
     * @return {@code true} if the transition is permitted
     */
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

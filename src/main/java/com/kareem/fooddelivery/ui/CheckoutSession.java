package com.kareem.fooddelivery.ui;

import java.util.Objects;

public final class CheckoutSession {
    private Long orderId;

    public Long getOrderId() {
        return orderId;
    }

    public boolean hasActiveOrder() {
        return orderId != null;
    }

    public void startOrder(Long orderId) {
        Objects.requireNonNull(orderId, "orderId");
        if (hasActiveOrder()) {
            throw new IllegalStateException("A checkout order is already active");
        }
        this.orderId = orderId;
    }

    public void clearIfOrder(Long orderId) {
        if (Objects.equals(this.orderId, orderId)) {
            clear();
        }
    }

    public void clear() {
        orderId = null;
    }
}

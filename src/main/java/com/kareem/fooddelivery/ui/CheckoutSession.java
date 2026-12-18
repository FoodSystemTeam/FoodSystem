package com.kareem.fooddelivery.ui;

import com.kareem.fooddelivery.model.Bill;
import java.util.Objects;

public final class CheckoutSession {
    private Long orderId;
    private Bill bill;

    public Long getOrderId() {
        return orderId;
    }

    public Bill getBill() {
        return bill;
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
        this.bill = null;
    }

    public void storeBill(Bill bill) {
        if (!hasActiveOrder()) {
            throw new IllegalStateException("Cannot store a bill without an active order");
        }
        this.bill = Objects.requireNonNull(bill, "bill");
    }

    public void clearIfOrder(Long orderId) {
        if (Objects.equals(this.orderId, orderId)) {
            clear();
        }
    }

    public void clear() {
        orderId = null;
        bill = null;
    }
}

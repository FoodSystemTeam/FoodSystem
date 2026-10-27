package com.kareem.fooddelivery.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Payment implements Identifiable {
    private Long id;
    private final Long orderId;
    private final PaymentMethod method;
    private final BigDecimal amount;
    private final PaymentStatus status;
    private final LocalDateTime createdAt = LocalDateTime.now();

    public Payment(Long orderId, PaymentMethod method, BigDecimal amount, PaymentStatus status) {
        this.orderId = orderId;
        this.method = method;
        this.amount = amount;
        this.status = status;
    }

    @Override public Long getId() { return id; }
    @Override public void setId(Long id) { this.id = id; }
    public Long getOrderId() { return orderId; }
    public PaymentMethod getMethod() { return method; }
    public BigDecimal getAmount() { return amount; }
    public PaymentStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}

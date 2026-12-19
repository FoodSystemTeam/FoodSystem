package com.kareem.fooddelivery.service;

import com.kareem.fooddelivery.model.PaymentMethod;
import com.kareem.fooddelivery.model.PaymentStatus;
import java.math.BigDecimal;

/** Decides whether a tender covers an amount due. */
public interface PaymentProcessor {
    /**
     * Processes a payment tender.
     *
     * @param method payment method used
     * @param amountDue amount owed
     * @param amountTendered amount tendered
     * @return resulting payment status
     * @throws IllegalArgumentException if the processor does not support the method
     */
    PaymentStatus process(PaymentMethod method, BigDecimal amountDue, BigDecimal amountTendered);
}

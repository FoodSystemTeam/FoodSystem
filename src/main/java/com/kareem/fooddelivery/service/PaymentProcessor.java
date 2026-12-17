package com.kareem.fooddelivery.service;

import com.kareem.fooddelivery.model.PaymentMethod;
import com.kareem.fooddelivery.model.PaymentStatus;
import java.math.BigDecimal;

/** Decides whether a tender covers an amount due. */
public interface PaymentProcessor {
    PaymentStatus process(PaymentMethod method, BigDecimal amountDue, BigDecimal amountTendered);
}

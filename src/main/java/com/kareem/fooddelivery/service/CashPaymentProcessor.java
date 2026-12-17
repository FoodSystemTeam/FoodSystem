package com.kareem.fooddelivery.service;

import com.kareem.fooddelivery.model.PaymentMethod;
import com.kareem.fooddelivery.model.PaymentStatus;
import java.math.BigDecimal;

/** Cash tender policy, including a zero cash payment for a zero balance. */
public class CashPaymentProcessor implements PaymentProcessor {
    @Override
    public PaymentStatus process(PaymentMethod method, BigDecimal amountDue, BigDecimal amountTendered) {
        if (method != PaymentMethod.CASH) {
            throw new IllegalArgumentException("Cash processor only supports CASH");
        }
        if (amountDue == null || amountDue.signum() < 0
                || amountTendered == null || amountTendered.signum() < 0
                || (amountDue.signum() > 0 && amountTendered.signum() == 0)
                || amountTendered.compareTo(amountDue) < 0) {
            return PaymentStatus.FAILED;
        }
        return PaymentStatus.PAID;
    }
}

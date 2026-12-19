package com.kareem.fooddelivery.repository;

import com.kareem.fooddelivery.model.Payment;
import java.util.List;

/** Persistence operations specific to payments. */
public interface PaymentRepository extends Repository<Payment> {
    /**
     * Finds payment records associated with an order.
     *
     * @param orderId identifier of the order
     * @return payments recorded for the order
     */
    List<Payment> findByOrderId(Long orderId);
}

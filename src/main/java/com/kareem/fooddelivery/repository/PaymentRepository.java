package com.kareem.fooddelivery.repository;

import com.kareem.fooddelivery.model.Payment;
import java.util.List;

public interface PaymentRepository extends Repository<Payment> {
    List<Payment> findByOrderId(Long orderId);
}

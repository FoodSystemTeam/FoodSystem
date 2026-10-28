package com.kareem.fooddelivery.repository;

import com.kareem.fooddelivery.model.Payment;
import java.util.List;
import java.util.stream.Collectors;

public class InMemoryPaymentRepository extends InMemoryRepository<Payment> implements PaymentRepository {
    @Override
    public List<Payment> findByOrderId(Long orderId) {
        return store.values().stream()
                .filter(p -> p.getOrderId().equals(orderId))
                .collect(Collectors.toList());
    }
}

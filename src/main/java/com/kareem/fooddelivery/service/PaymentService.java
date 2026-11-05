package com.kareem.fooddelivery.service;

import com.kareem.fooddelivery.exception.InvalidPaymentException;
import com.kareem.fooddelivery.exception.NotFoundException;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.Payment;
import com.kareem.fooddelivery.model.PaymentMethod;
import com.kareem.fooddelivery.model.PaymentStatus;
import com.kareem.fooddelivery.repository.OrderRepository;
import com.kareem.fooddelivery.repository.PaymentRepository;
import java.math.BigDecimal;
import java.util.List;

/** US4.4 - cash payment. A rejected amount is recorded as FAILED, then an exception is thrown. */
public class PaymentService {
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;

    public PaymentService(OrderRepository orderRepository, PaymentRepository paymentRepository) {
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
    }

    public Payment payCash(Long orderId, BigDecimal amountTendered) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order not found: " + orderId));
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new InvalidPaymentException("Cannot pay for a cancelled order");
        }
        if (order.getBill() == null) {
            throw new InvalidPaymentException("Order has no bill yet");
        }
        if (isPaid(orderId)) {
            throw new InvalidPaymentException("Order is already paid");
        }

        BigDecimal due = order.getBill().getFinalTotal();
        if (amountTendered == null || amountTendered.signum() <= 0 || amountTendered.compareTo(due) < 0) {
            BigDecimal recorded = amountTendered == null ? BigDecimal.ZERO : amountTendered;
            paymentRepository.save(new Payment(orderId, PaymentMethod.CASH, recorded, PaymentStatus.FAILED));
            throw new InvalidPaymentException("Invalid cash amount. Amount due: " + due);
        }
        return paymentRepository.save(new Payment(orderId, PaymentMethod.CASH, amountTendered, PaymentStatus.PAID));
    }

    public boolean isPaid(Long orderId) {
        return paymentRepository.findByOrderId(orderId).stream()
                .anyMatch(p -> p.getStatus() == PaymentStatus.PAID);
    }

    public List<Payment> getPayments(Long orderId) {
        return paymentRepository.findByOrderId(orderId);
    }
}

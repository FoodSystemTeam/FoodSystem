package com.kareem.fooddelivery.service;

import com.kareem.fooddelivery.exception.InvalidPaymentException;
import com.kareem.fooddelivery.exception.NotFoundException;
import com.kareem.fooddelivery.model.Bill;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.Payment;
import com.kareem.fooddelivery.model.PaymentMethod;
import com.kareem.fooddelivery.model.PaymentStatus;
import com.kareem.fooddelivery.repository.OrderRepository;
import com.kareem.fooddelivery.repository.PaymentRepository;
import com.kareem.fooddelivery.util.SystemTimeProvider;
import com.kareem.fooddelivery.util.TimeProvider;
import java.math.BigDecimal;
import java.util.List;

/** US4.4 - cash payment. A rejected amount is recorded as FAILED, then an exception is thrown. */
public class PaymentService {
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentProcessor processor;
    private final TimeProvider timeProvider;

    public PaymentService(OrderRepository orderRepository, PaymentRepository paymentRepository) {
        this(orderRepository, paymentRepository, new CashPaymentProcessor(), new SystemTimeProvider());
    }

    public PaymentService(OrderRepository orderRepository, PaymentRepository paymentRepository,
                          PaymentProcessor processor) {
        this(orderRepository, paymentRepository, processor, new SystemTimeProvider());
    }

    public PaymentService(OrderRepository orderRepository, PaymentRepository paymentRepository,
                          TimeProvider timeProvider) {
        this(orderRepository, paymentRepository, new CashPaymentProcessor(), timeProvider);
    }

    public PaymentService(OrderRepository orderRepository, PaymentRepository paymentRepository,
                          PaymentProcessor processor, TimeProvider timeProvider) {
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.processor = java.util.Objects.requireNonNull(processor, "processor");
        this.timeProvider = java.util.Objects.requireNonNull(timeProvider, "timeProvider");
    }

    public Payment payCash(Long orderId, BigDecimal amountTendered) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException(ServiceMessages.ORDER_NOT_FOUND + orderId));
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new InvalidPaymentException("Cannot pay for a cancelled order");
        }
        Bill bill = order.getBill();
        if (bill == null) {
            throw new InvalidPaymentException("Order has no bill yet");
        }
        BigDecimal due = bill.getFinalTotal();
        if (due == null || due.signum() < 0) {
            throw new InvalidPaymentException("Bill amount due must be nonnegative");
        }
        if (isPaid(orderId)) {
            throw new InvalidPaymentException("Order is already paid");
        }

        PaymentStatus result = processor.process(PaymentMethod.CASH, due, amountTendered);
        if (result != PaymentStatus.PAID) {
            BigDecimal recorded = amountTendered == null ? BigDecimal.ZERO : amountTendered;
            paymentRepository.save(new Payment(orderId, PaymentMethod.CASH, recorded, PaymentStatus.FAILED,
                    timeProvider));
            throw new InvalidPaymentException("Invalid cash amount. Amount due: " + due);
        }
        return paymentRepository.save(new Payment(orderId, PaymentMethod.CASH, amountTendered, result,
                timeProvider));
    }

    public boolean isPaid(Long orderId) {
        return paymentRepository.findByOrderId(orderId).stream()
                .anyMatch(p -> p.getStatus() == PaymentStatus.PAID);
    }

    public List<Payment> getPayments(Long orderId) {
        return paymentRepository.findByOrderId(orderId);
    }
}

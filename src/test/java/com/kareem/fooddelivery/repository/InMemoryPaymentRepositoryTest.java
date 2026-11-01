package com.kareem.fooddelivery.repository;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kareem.fooddelivery.model.Payment;
import com.kareem.fooddelivery.model.PaymentMethod;
import com.kareem.fooddelivery.model.PaymentStatus;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class InMemoryPaymentRepositoryTest {
    private static final Long ORDER_ONE = 101L;
    private static final Long ORDER_TWO = 202L;

    @Test
    void savesPaymentWithGeneratedIdAndRetrievesItById() {
        InMemoryPaymentRepository repository = new InMemoryPaymentRepository();
        Payment payment = payment(ORDER_ONE, "12.50", PaymentStatus.PAID);

        assertSame(payment, repository.save(payment));

        assertEquals(1L, payment.getId());
        assertSame(payment, repository.findById(payment.getId()).orElse(null));
        assertEquals(PaymentStatus.PAID, payment.getStatus());
        assertEquals(new BigDecimal("12.50"), payment.getAmount());
        assertEquals(PaymentMethod.CASH, payment.getMethod());
    }

    @Test
    void findsPaymentsForOnlyTheRequestedOrder() {
        InMemoryPaymentRepository repository = new InMemoryPaymentRepository();
        Payment first = repository.save(payment(ORDER_ONE, "5.00", PaymentStatus.FAILED));
        Payment second = repository.save(payment(ORDER_TWO, "8.00", PaymentStatus.PAID));

        assertEquals(Collections.singletonList(first), repository.findByOrderId(ORDER_ONE));
        assertEquals(Collections.singletonList(second), repository.findByOrderId(ORDER_TWO));
    }

    @Test
    void returnsEmptyListWhenOrderHasNoPayments() {
        InMemoryPaymentRepository repository = new InMemoryPaymentRepository();

        assertTrue(repository.findByOrderId(ORDER_ONE).isEmpty());
    }

    @Test
    void returnsMultiplePaymentAttemptsForSameOrderInInsertionOrder() {
        InMemoryPaymentRepository repository = new InMemoryPaymentRepository();
        Payment failed = repository.save(payment(ORDER_ONE, "10.00", PaymentStatus.FAILED));
        Payment paid = repository.save(payment(ORDER_ONE, "12.50", PaymentStatus.PAID));

        List<Payment> history = repository.findByOrderId(ORDER_ONE);

        assertEquals(Arrays.asList(failed, paid), history);
        assertEquals(PaymentStatus.FAILED, history.get(0).getStatus());
        assertEquals(new BigDecimal("10.00"), history.get(0).getAmount());
        assertEquals(PaymentStatus.PAID, history.get(1).getStatus());
        assertEquals(new BigDecimal("12.50"), history.get(1).getAmount());
    }

    @Test
    void savingSamePaymentAgainUpdatesTheExistingEntryWithoutDuplicatingIt() {
        InMemoryPaymentRepository repository = new InMemoryPaymentRepository();
        Payment payment = repository.save(payment(ORDER_ONE, "10.00", PaymentStatus.FAILED));

        assertSame(payment, repository.save(payment));

        assertSame(payment, repository.findById(payment.getId()).orElse(null));
        assertEquals(Collections.singletonList(payment), repository.findByOrderId(ORDER_ONE));
        assertEquals(1, repository.findAll().size());
    }

    @Test
    void generatedIdAfterPreassignedIdDoesNotOverwriteExistingPayment() {
        InMemoryPaymentRepository repository = new InMemoryPaymentRepository();
        Payment preassigned = payment(ORDER_ONE, "15.00", PaymentStatus.PAID);
        preassigned.setId(1L);
        repository.save(preassigned);
        Payment generated = payment(ORDER_TWO, "8.00", PaymentStatus.FAILED);

        repository.save(generated);

        assertAll(
                () -> assertNotEquals(preassigned.getId(), generated.getId(),
                        "Generated payment ID must not collide with an existing preassigned ID"),
                () -> assertSame(preassigned, repository.findById(preassigned.getId()).orElse(null),
                        "Saving a second payment must not replace the first payment"),
                () -> assertSame(generated, repository.findById(generated.getId()).orElse(null)),
                () -> assertEquals(2, repository.findAll().size()));
    }

    private static Payment payment(Long orderId, String amount, PaymentStatus status) {
        return new Payment(orderId, PaymentMethod.CASH, new BigDecimal(amount), status);
    }
}

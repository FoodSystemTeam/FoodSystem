package com.kareem.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {
    private static final Long ORDER_ID = 17L;
    private static final BigDecimal AMOUNT_DUE = new BigDecimal("12.50");

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private PaymentRepository paymentRepository;

    private PaymentService service;

    @BeforeEach
    void setUp() {
        service = new PaymentService(orderRepository, paymentRepository);
    }

    @Test
    void paysExactAmountAndPersistsPaidCashPayment() {
        stubOrder(orderWithBill(OrderStatus.PENDING));
        Payment paid = payment(PaymentStatus.PAID, AMOUNT_DUE);
        when(paymentRepository.findByOrderId(ORDER_ID))
                .thenReturn(Collections.<Payment>emptyList(), Collections.singletonList(paid));
        when(paymentRepository.save(any(Payment.class))).thenReturn(paid);

        Payment result = service.payCash(ORDER_ID, AMOUNT_DUE);

        assertSame(paid, result);
        assertPayment(paid, AMOUNT_DUE, PaymentStatus.PAID);
        assertTrue(service.isPaid(ORDER_ID));
        verify(paymentRepository).save(any(Payment.class));
    }

    @Test
    void acceptsOverpaymentAndRecordsTheFullTenderedAmountWithoutChange() {
        stubOrder(orderWithBill(OrderStatus.PENDING));
        BigDecimal tendered = new BigDecimal("20.00");
        when(paymentRepository.findByOrderId(ORDER_ID)).thenReturn(Collections.<Payment>emptyList());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Payment result = service.payCash(ORDER_ID, tendered);

        assertPayment(result, tendered, PaymentStatus.PAID);
        assertEquals(new BigDecimal("7.50"), result.getAmount().subtract(AMOUNT_DUE));
    }

    @Test
    void acceptsPaymentForDeliveredOrder() {
        stubOrder(orderWithBill(OrderStatus.DELIVERED));
        when(paymentRepository.findByOrderId(ORDER_ID)).thenReturn(Collections.<Payment>emptyList());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Payment payment = service.payCash(ORDER_ID, AMOUNT_DUE);

        assertPayment(payment, AMOUNT_DUE, PaymentStatus.PAID);
        verify(paymentRepository).save(any(Payment.class));
    }

    @Test
    void rejectsNonexistentOrderWithoutQueryingOrSavingPayments() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.empty());

        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> service.payCash(ORDER_ID, AMOUNT_DUE));

        assertEquals("Order not found: 17", exception.getMessage());
        verify(paymentRepository, never()).findByOrderId(ORDER_ID);
        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void rejectsOrderWithoutBillWithoutQueryingOrSavingPayments() {
        stubOrder(orderWithBill(null));

        InvalidPaymentException exception = assertThrows(InvalidPaymentException.class,
                () -> service.payCash(ORDER_ID, AMOUNT_DUE));

        assertEquals("Order has no bill yet", exception.getMessage());
        verify(paymentRepository, never()).findByOrderId(ORDER_ID);
        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void rejectsCancelledOrderWithoutQueryingOrSavingPayments() {
        stubOrder(orderWithBill(OrderStatus.CANCELLED));

        InvalidPaymentException exception = assertThrows(InvalidPaymentException.class,
                () -> service.payCash(ORDER_ID, AMOUNT_DUE));

        assertEquals("Cannot pay for a cancelled order", exception.getMessage());
        verify(paymentRepository, never()).findByOrderId(ORDER_ID);
        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void rejectsAlreadyPaidOrderWithoutSavingAnotherPayment() {
        stubOrder(orderWithBill(OrderStatus.PENDING));
        when(paymentRepository.findByOrderId(ORDER_ID))
                .thenReturn(Collections.singletonList(payment(PaymentStatus.PAID, AMOUNT_DUE)));

        InvalidPaymentException exception = assertThrows(InvalidPaymentException.class,
                () -> service.payCash(ORDER_ID, AMOUNT_DUE));

        assertEquals("Order is already paid", exception.getMessage());
        verify(paymentRepository).findByOrderId(ORDER_ID);
        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @ParameterizedTest
    @CsvSource({
        "12.49, 12.49",
        "0, 0",
        "-1.00, -1.00"
    })
    void recordsFailedPaymentForInsufficientZeroAndNegativeTender(String tendered, String recorded) {
        stubOrder(orderWithBill(OrderStatus.PENDING));
        when(paymentRepository.findByOrderId(ORDER_ID)).thenReturn(Collections.<Payment>emptyList());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        InvalidPaymentException exception = assertThrows(InvalidPaymentException.class,
                () -> service.payCash(ORDER_ID, new BigDecimal(tendered)));

        assertEquals("Invalid cash amount. Amount due: 12.50", exception.getMessage());
        ArgumentCaptor<Payment> savedPayment = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(savedPayment.capture());
        assertPayment(savedPayment.getValue(), new BigDecimal(recorded), PaymentStatus.FAILED);
        assertFalse(savedPayment.getValue().getStatus() == PaymentStatus.PAID);
        assertFalse(service.isPaid(ORDER_ID));
    }

    @Test
    void recordsNullTenderAsZeroFailedPayment() {
        stubOrder(orderWithBill(OrderStatus.PENDING));
        when(paymentRepository.findByOrderId(ORDER_ID)).thenReturn(Collections.<Payment>emptyList());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        InvalidPaymentException exception = assertThrows(InvalidPaymentException.class,
                () -> service.payCash(ORDER_ID, null));

        assertEquals("Invalid cash amount. Amount due: 12.50", exception.getMessage());
        ArgumentCaptor<Payment> savedPayment = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(savedPayment.capture());
        assertPayment(savedPayment.getValue(), BigDecimal.ZERO, PaymentStatus.FAILED);
        assertFalse(service.isPaid(ORDER_ID));
    }

    @Test
    void failedTenderCanBeRetriedSuccessfully() {
        stubOrder(orderWithBill(OrderStatus.PENDING));
        Payment failed = payment(PaymentStatus.FAILED, new BigDecimal("10.00"));
        when(paymentRepository.findByOrderId(ORDER_ID))
                .thenReturn(Collections.<Payment>emptyList(), Collections.singletonList(failed));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThrows(InvalidPaymentException.class,
                () -> service.payCash(ORDER_ID, new BigDecimal("10.00")));
        Payment successfulRetry = service.payCash(ORDER_ID, AMOUNT_DUE);

        ArgumentCaptor<Payment> savedPayments = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository, org.mockito.Mockito.times(2)).save(savedPayments.capture());
        List<Payment> records = savedPayments.getAllValues();
        assertPayment(records.get(0), new BigDecimal("10.00"), PaymentStatus.FAILED);
        assertPayment(records.get(1), AMOUNT_DUE, PaymentStatus.PAID);
        assertPayment(successfulRetry, AMOUNT_DUE, PaymentStatus.PAID);
    }

    @Test
    void isPaidReturnsFalseWhenThereAreNoPayments() {
        when(paymentRepository.findByOrderId(ORDER_ID)).thenReturn(Collections.<Payment>emptyList());

        assertFalse(service.isPaid(ORDER_ID));
    }

    @Test
    void isPaidReturnsFalseWhenAllPaymentsFailed() {
        when(paymentRepository.findByOrderId(ORDER_ID)).thenReturn(Arrays.asList(
                payment(PaymentStatus.FAILED, new BigDecimal("5.00")),
                payment(PaymentStatus.FAILED, new BigDecimal("10.00"))));

        assertFalse(service.isPaid(ORDER_ID));
    }

    @Test
    void isPaidReturnsTrueWhenAnyPaymentIsPaid() {
        when(paymentRepository.findByOrderId(ORDER_ID)).thenReturn(Arrays.asList(
                payment(PaymentStatus.FAILED, new BigDecimal("10.00")),
                payment(PaymentStatus.PAID, AMOUNT_DUE)));

        assertTrue(service.isPaid(ORDER_ID));
    }

    @Test
    void returnsOrderPaymentHistoryFromRepository() {
        List<Payment> history = Arrays.asList(
                payment(PaymentStatus.FAILED, new BigDecimal("10.00")),
                payment(PaymentStatus.PAID, AMOUNT_DUE));
        when(paymentRepository.findByOrderId(ORDER_ID)).thenReturn(history);

        assertSame(history, service.getPayments(ORDER_ID));
        verify(paymentRepository).findByOrderId(ORDER_ID);
    }

    @Test
    void returnsEmptyOrderPaymentHistoryWhenNoPaymentsExist() {
        List<Payment> history = Collections.emptyList();
        when(paymentRepository.findByOrderId(ORDER_ID)).thenReturn(history);

        assertSame(history, service.getPayments(ORDER_ID));
    }

    @Test
    void propagatesSuccessfulPaymentRepositorySaveFailure() {
        stubOrder(orderWithBill(OrderStatus.PENDING));
        when(paymentRepository.findByOrderId(ORDER_ID)).thenReturn(Collections.<Payment>emptyList());
        doThrow(new IllegalStateException("payment store unavailable"))
                .when(paymentRepository).save(any(Payment.class));

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> service.payCash(ORDER_ID, AMOUNT_DUE));

        assertEquals("payment store unavailable", exception.getMessage());
        verify(paymentRepository).save(any(Payment.class));
    }

    @Test
    void failedPaymentSaveFailurePropagatesInsteadOfInvalidPaymentException() {
        stubOrder(orderWithBill(OrderStatus.PENDING));
        when(paymentRepository.findByOrderId(ORDER_ID)).thenReturn(Collections.<Payment>emptyList());
        doThrow(new IllegalStateException("payment store unavailable"))
                .when(paymentRepository).save(any(Payment.class));

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> service.payCash(ORDER_ID, new BigDecimal("10.00")));

        assertEquals("payment store unavailable", exception.getMessage());
        verify(paymentRepository).save(any(Payment.class));
    }

    private void stubOrder(Order order) {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));
    }

    private static Order orderWithBill(OrderStatus status) {
        Order order = new Order(3L, 8L, Collections.emptyList(), null);
        order.setId(ORDER_ID);
        order.setStatus(status);
        if (status != null) {
            order.setBill(new Bill(new BigDecimal("10.00"), new BigDecimal("2.50"),
                    BigDecimal.ZERO, AMOUNT_DUE, "NORMAL"));
        }
        return order;
    }

    private static Payment payment(PaymentStatus status, BigDecimal amount) {
        return new Payment(ORDER_ID, PaymentMethod.CASH, amount, status);
    }

    private static void assertPayment(Payment payment, BigDecimal amount, PaymentStatus status) {
        assertEquals(ORDER_ID, payment.getOrderId());
        assertEquals(PaymentMethod.CASH, payment.getMethod());
        assertEquals(amount, payment.getAmount());
        assertEquals(status, payment.getStatus());
    }
}

package com.kareem.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kareem.fooddelivery.exception.InvalidPaymentException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Bill;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.Payment;
import com.kareem.fooddelivery.model.PaymentMethod;
import com.kareem.fooddelivery.model.PaymentStatus;
import com.kareem.fooddelivery.repository.OrderRepository;
import com.kareem.fooddelivery.repository.PaymentRepository;
import com.kareem.fooddelivery.util.TimeProvider;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentProcessorIntegrationTest {
    private static final Long ORDER_ID = 17L;
    private static final BigDecimal AMOUNT_DUE = new BigDecimal("12.50");

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private PaymentProcessor processor;
    @Mock
    private TimeProvider timeProvider;

    private CashPaymentProcessor cashProcessor;
    private LocalDateTime paymentTime;

    @BeforeEach
    void setUp() {
        cashProcessor = new CashPaymentProcessor();
        paymentTime = LocalDateTime.of(2026, 3, 10, 14, 30);
    }

    @Test
    void cashProcessorAcceptsExactTender() {
        assertEquals(PaymentStatus.PAID,
                cashProcessor.process(PaymentMethod.CASH, AMOUNT_DUE, AMOUNT_DUE));
    }

    @Test
    void cashProcessorAcceptsOverpayment() {
        assertEquals(PaymentStatus.PAID,
                cashProcessor.process(PaymentMethod.CASH, AMOUNT_DUE, new BigDecimal("20.00")));
    }

    @Test
    void cashProcessorAcceptsZeroTenderWhenDueIsZero() {
        assertEquals(PaymentStatus.PAID,
                cashProcessor.process(PaymentMethod.CASH, BigDecimal.ZERO, BigDecimal.ZERO));
    }

    @Test
    void cashProcessorRejectsZeroTenderForPositiveDue() {
        assertEquals(PaymentStatus.FAILED,
                cashProcessor.process(PaymentMethod.CASH, AMOUNT_DUE, BigDecimal.ZERO));
    }

    @Test
    void cashProcessorRejectsNegativeAndInsufficientTender() {
        assertEquals(PaymentStatus.FAILED,
                cashProcessor.process(PaymentMethod.CASH, AMOUNT_DUE, new BigDecimal("-1.00")));
        assertEquals(PaymentStatus.FAILED,
                cashProcessor.process(PaymentMethod.CASH, AMOUNT_DUE, new BigDecimal("12.49")));
    }

    @Test
    void cashProcessorRejectsNullDueOrTender() {
        assertEquals(PaymentStatus.FAILED,
                cashProcessor.process(PaymentMethod.CASH, null, AMOUNT_DUE));
        assertEquals(PaymentStatus.FAILED,
                cashProcessor.process(PaymentMethod.CASH, AMOUNT_DUE, null));
    }

    @Test
    void cashProcessorRejectsUnsupportedPaymentMethod() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> cashProcessor.process(
                        null,
                        AMOUNT_DUE,
                        AMOUNT_DUE));

        assertEquals("Cash processor only supports CASH", exception.getMessage());
    }

    @Test
    void paymentServiceDelegatesSuccessParametersAndPersistsPaidPayment() {
        stubOrder(orderWithBill(OrderStatus.PENDING));
        stubTime();
        when(processor.process(PaymentMethod.CASH, AMOUNT_DUE, AMOUNT_DUE))
                .thenReturn(PaymentStatus.PAID);
        Payment paid = new Payment(
                ORDER_ID, PaymentMethod.CASH, AMOUNT_DUE, PaymentStatus.PAID, timeProvider);
        when(paymentRepository.save(any(Payment.class))).thenReturn(paid);
        when(paymentRepository.findByOrderId(ORDER_ID))
                .thenReturn(Collections.emptyList(), Collections.singletonList(paid));
        PaymentService service = new PaymentService(
                orderRepository, paymentRepository, processor, timeProvider);

        Payment payment = service.payCash(ORDER_ID, AMOUNT_DUE);

        verify(processor, times(1))
                .process(PaymentMethod.CASH, AMOUNT_DUE, AMOUNT_DUE);
        assertPayment(payment, AMOUNT_DUE, PaymentStatus.PAID);
        assertTrue(service.isPaid(ORDER_ID));
        verify(paymentRepository).save(any(Payment.class));
    }

    @Test
    void paymentServiceDelegatesFailureAndPersistsFailedPayment() {
        stubOrder(orderWithBill(OrderStatus.PENDING));
        stubTime();
        when(paymentRepository.findByOrderId(ORDER_ID))
                .thenReturn(Collections.emptyList());
        when(processor.process(PaymentMethod.CASH, AMOUNT_DUE, new BigDecimal("10.00")))
                .thenReturn(PaymentStatus.FAILED);
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        PaymentService service = new PaymentService(
                orderRepository, paymentRepository, processor, timeProvider);

        InvalidPaymentException exception = assertThrows(InvalidPaymentException.class,
                () -> service.payCash(ORDER_ID, new BigDecimal("10.00")));

        assertEquals("Invalid cash amount. Amount due: 12.50", exception.getMessage());
        verify(processor).process(
                PaymentMethod.CASH,
                AMOUNT_DUE,
                new BigDecimal("10.00"));
        ArgumentCaptor<Payment> failedPayment = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(failedPayment.capture());
        assertPayment(failedPayment.getValue(), new BigDecimal("10.00"), PaymentStatus.FAILED);
        assertEquals(paymentTime, failedPayment.getValue().getCreatedAt());
        assertFalse(service.isPaid(ORDER_ID));
    }

    @Test
    void paymentServiceRecordsZeroForNullTenderWhenProcessorFails() {
        stubOrder(orderWithBill(OrderStatus.PENDING));
        stubTime();
        when(paymentRepository.findByOrderId(ORDER_ID))
                .thenReturn(Collections.emptyList());
        when(processor.process(PaymentMethod.CASH, AMOUNT_DUE, null))
                .thenReturn(PaymentStatus.FAILED);
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        PaymentService service = new PaymentService(
                orderRepository, paymentRepository, processor, timeProvider);

        assertThrows(InvalidPaymentException.class,
                () -> service.payCash(ORDER_ID, null));

        verify(processor).process(PaymentMethod.CASH, AMOUNT_DUE, null);
        ArgumentCaptor<Payment> failedPayment = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(failedPayment.capture());
        assertPayment(failedPayment.getValue(), BigDecimal.ZERO, PaymentStatus.FAILED);
    }

    @Test
    void processorExceptionPropagatesAndPersistsNothing() {
        stubOrder(orderWithBill(OrderStatus.PENDING));
        when(paymentRepository.findByOrderId(ORDER_ID))
                .thenReturn(Collections.emptyList());
        doThrow(new IllegalStateException("processor unavailable"))
                .when(processor).process(PaymentMethod.CASH, AMOUNT_DUE, AMOUNT_DUE);
        PaymentService service = new PaymentService(
                orderRepository, paymentRepository, processor, timeProvider);

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> service.payCash(ORDER_ID, AMOUNT_DUE));

        assertEquals("processor unavailable", exception.getMessage());
        verify(processor).process(PaymentMethod.CASH, AMOUNT_DUE, AMOUNT_DUE);
        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void processorFailureAfterAlreadyPaidCheckDoesNotRunProcessorOrSave() {
        stubOrder(orderWithBill(OrderStatus.PENDING));
        when(paymentRepository.findByOrderId(ORDER_ID))
                .thenReturn(Collections.singletonList(
                        new Payment(ORDER_ID, PaymentMethod.CASH, AMOUNT_DUE, PaymentStatus.PAID)));
        PaymentService service = new PaymentService(
                orderRepository, paymentRepository, processor, timeProvider);

        InvalidPaymentException exception = assertThrows(InvalidPaymentException.class,
                () -> service.payCash(ORDER_ID, AMOUNT_DUE));

        assertEquals("Order is already paid", exception.getMessage());
        verify(processor, never()).process(any(), any(), any());
        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void failedAttemptCanBeRetriedThroughSameInjectedProcessor() {
        stubOrder(orderWithBill(OrderStatus.PENDING));
        stubTime();
        when(paymentRepository.findByOrderId(ORDER_ID))
                .thenReturn(
                        Collections.emptyList(),
                        Collections.singletonList(
                                new Payment(ORDER_ID, PaymentMethod.CASH, new BigDecimal("10.00"),
                                        PaymentStatus.FAILED)));
        when(processor.process(PaymentMethod.CASH, AMOUNT_DUE, new BigDecimal("10.00")))
                .thenReturn(PaymentStatus.FAILED);
        when(processor.process(PaymentMethod.CASH, AMOUNT_DUE, AMOUNT_DUE))
                .thenReturn(PaymentStatus.PAID);
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        PaymentService service = new PaymentService(
                orderRepository, paymentRepository, processor, timeProvider);

        assertThrows(InvalidPaymentException.class,
                () -> service.payCash(ORDER_ID, new BigDecimal("10.00")));
        Payment retry = service.payCash(ORDER_ID, AMOUNT_DUE);

        verify(processor).process(PaymentMethod.CASH, AMOUNT_DUE, new BigDecimal("10.00"));
        verify(processor).process(PaymentMethod.CASH, AMOUNT_DUE, AMOUNT_DUE);
        verify(paymentRepository, times(2)).save(any(Payment.class));
        assertPayment(retry, AMOUNT_DUE, PaymentStatus.PAID);
    }

    @Test
    void cashProcessorIsUsedByLegacyPaymentServiceConstructor() {
        stubOrder(orderWithBill(OrderStatus.PENDING));
        when(paymentRepository.findByOrderId(ORDER_ID))
                .thenReturn(Collections.emptyList());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        PaymentService service = new PaymentService(orderRepository, paymentRepository);

        Payment payment = service.payCash(ORDER_ID, AMOUNT_DUE);

        assertPayment(payment, AMOUNT_DUE, PaymentStatus.PAID);
        verify(paymentRepository).save(any(Payment.class));
    }

    @Test
    void paymentServiceRejectsNullProcessor() {
        assertThrows(NullPointerException.class,
                () -> new PaymentService(
                        orderRepository,
                        paymentRepository,
                        (PaymentProcessor) null,
                        timeProvider));
    }

    @Test
    void paymentServiceRejectsNullTimeProvider() {
        assertThrows(NullPointerException.class,
                () -> new PaymentService(
                        orderRepository,
                        paymentRepository,
                        cashProcessor,
                        null));
    }

    @Test
    void repositorySaveFailurePreventsSuccessfulPaymentFromReturning() {
        stubOrder(orderWithBill(OrderStatus.PENDING));
        stubTime();
        when(paymentRepository.findByOrderId(ORDER_ID))
                .thenReturn(Collections.emptyList());
        when(processor.process(PaymentMethod.CASH, AMOUNT_DUE, AMOUNT_DUE))
                .thenReturn(PaymentStatus.PAID);
        when(paymentRepository.save(any(Payment.class)))
                .thenThrow(new IllegalStateException("payment store unavailable"));
        PaymentService service = new PaymentService(
                orderRepository, paymentRepository, processor, timeProvider);

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> service.payCash(ORDER_ID, AMOUNT_DUE));

        assertEquals("payment store unavailable", exception.getMessage());
        verify(processor).process(PaymentMethod.CASH, AMOUNT_DUE, AMOUNT_DUE);
        verify(paymentRepository).save(any(Payment.class));
    }

    private void stubOrder(Order order) {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));
    }

    private void stubTime() {
        when(timeProvider.now()).thenReturn(paymentTime);
    }

    private static Order orderWithBill(OrderStatus status) {
        Order order = new Order(
                3L,
                8L,
                Collections.emptyList(),
                new Address("Main St", "Test City", 32.0, 35.0));
        order.setId(ORDER_ID);
        order.setStatus(status);
        order.setBill(new Bill(
                new BigDecimal("10.00"),
                new BigDecimal("2.50"),
                BigDecimal.ZERO,
                AMOUNT_DUE,
                "NORMAL"));
        return order;
    }

    private static void assertPayment(Payment payment, BigDecimal amount, PaymentStatus status) {
        assertEquals(ORDER_ID, payment.getOrderId());
        assertEquals(PaymentMethod.CASH, payment.getMethod());
        assertEquals(amount, payment.getAmount());
        assertEquals(status, payment.getStatus());
    }
}

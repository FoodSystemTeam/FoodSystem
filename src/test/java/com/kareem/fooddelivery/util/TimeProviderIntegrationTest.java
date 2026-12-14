package com.kareem.fooddelivery.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kareem.fooddelivery.exception.InvalidOrderException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.OrderItem;
import com.kareem.fooddelivery.model.Payment;
import com.kareem.fooddelivery.model.PaymentMethod;
import com.kareem.fooddelivery.model.PaymentStatus;
import com.kareem.fooddelivery.model.ScheduledOrder;
import com.kareem.fooddelivery.strategy.pricing.PeakHourPricingStrategy;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collections;
import org.junit.jupiter.api.Test;

class TimeProviderIntegrationTest {
    @Test
    void injectedTimeProviderControlsScheduledOrderFutureValidation() {
        TimeProvider timeProvider = mock(TimeProvider.class);
        LocalDateTime now = LocalDateTime.of(2026, 1, 15, 12, 0);
        ScheduledOrder order = scheduledOrder(LocalDateTime.of(2026, 1, 15, 12, 1));
        when(timeProvider.now()).thenReturn(now);

        order.validateTypeRules(timeProvider.now());

        verify(timeProvider).now();
    }

    @Test
    void scheduledOrderRejectsPastTimestampUsingInjectedTime() {
        LocalDateTime now = LocalDateTime.of(2026, 1, 15, 12, 0);
        ScheduledOrder order = scheduledOrder(LocalDateTime.of(2026, 1, 15, 11, 59));

        InvalidOrderException exception =
                assertThrows(InvalidOrderException.class, () -> order.validateTypeRules(now));

        assertEquals("Scheduled orders require a future delivery time", exception.getMessage());
    }

    @Test
    void scheduledOrderRejectsTimestampEqualToInjectedTime() {
        LocalDateTime now = LocalDateTime.of(2026, 1, 15, 12, 0);
        ScheduledOrder order = scheduledOrder(now);

        assertThrows(InvalidOrderException.class, () -> order.validateTypeRules(now));
    }

    @Test
    void scheduledOrderRejectsNullScheduleWithFixedTime() {
        ScheduledOrder order = scheduledOrder(null);

        assertThrows(InvalidOrderException.class,
                () -> order.validateTypeRules(LocalDateTime.of(2026, 1, 15, 12, 0)));
    }

    @Test
    void scheduledOrderRejectsNullInjectedTime() {
        ScheduledOrder order = scheduledOrder(LocalDateTime.of(2026, 1, 16, 12, 0));

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class, () -> order.validateTypeRules(null));

        assertEquals("Current time is required", exception.getMessage());
    }

    @Test
    void injectedTimeProviderSuppliesPaymentCreatedTimestamp() {
        TimeProvider timeProvider = mock(TimeProvider.class);
        LocalDateTime fixedTime = LocalDateTime.of(2026, 2, 20, 9, 30, 15);
        when(timeProvider.now()).thenReturn(fixedTime);

        Payment payment = new Payment(
                17L,
                PaymentMethod.CASH,
                new BigDecimal("12.50"),
                PaymentStatus.PAID,
                timeProvider);

        assertEquals(fixedTime, payment.getCreatedAt());
        verify(timeProvider).now();
    }

    @Test
    void paymentConstructorRejectsNullTimeProvider() {
        assertThrows(NullPointerException.class,
                () -> new Payment(
                        17L,
                        PaymentMethod.CASH,
                        new BigDecimal("12.50"),
                        PaymentStatus.PAID,
                        null));
    }

    @Test
    void paymentLegacyConstructorUsesSystemTimeProvider() {
        LocalDateTime before = LocalDateTime.now();
        Payment payment = new Payment(
                17L,
                PaymentMethod.CASH,
                new BigDecimal("12.50"),
                PaymentStatus.PAID);
        LocalDateTime after = LocalDateTime.now();

        assertEquals(false,
                payment.getCreatedAt().isBefore(before));
        assertEquals(false,
                payment.getCreatedAt().isAfter(after));
    }

    @Test
    void peakHourStrategyAppliesMultiplierAtConfiguredStartBoundary() {
        PeakHourPricingStrategy strategy = timedPeakStrategy(
                LocalTime.of(17, 0),
                LocalTime.of(20, 0),
                new LocalTime[]{LocalTime.of(17, 0)});

        assertEquals(new BigDecimal("3.000"),
                strategy.adjustDeliveryFee(new BigDecimal("2.00")));
    }

    @Test
    void peakHourStrategyRejectsTimeAtConfiguredEndBoundary() {
        PeakHourPricingStrategy strategy = timedPeakStrategy(
                LocalTime.of(17, 0),
                LocalTime.of(20, 0),
                new LocalTime[]{LocalTime.of(20, 0)});

        assertEquals(new BigDecimal("2.00"),
                strategy.adjustDeliveryFee(new BigDecimal("2.00")));
    }

    @Test
    void peakHourStrategyPreservesFeeBeforePeakWindow() {
        PeakHourPricingStrategy strategy = timedPeakStrategy(
                LocalTime.of(17, 0),
                LocalTime.of(20, 0),
                new LocalTime[]{LocalTime.of(16, 59)});

        assertEquals(new BigDecimal("2.00"),
                strategy.adjustDeliveryFee(new BigDecimal("2.00")));
    }

    @Test
    void peakHourStrategySupportsOvernightWindowAcrossMidnight() {
        PeakHourPricingStrategy strategy = timedPeakStrategy(
                LocalTime.of(22, 0),
                LocalTime.of(2, 0),
                new LocalTime[]{LocalTime.of(23, 30)});

        assertEquals(new BigDecimal("3.000"),
                strategy.adjustDeliveryFee(new BigDecimal("2.00")));
    }

    @Test
    void peakHourStrategySupportsOvernightOffPeakTime() {
        PeakHourPricingStrategy strategy = timedPeakStrategy(
                LocalTime.of(22, 0),
                LocalTime.of(2, 0),
                new LocalTime[]{LocalTime.of(12, 0)});

        assertEquals(new BigDecimal("2.00"),
                strategy.adjustDeliveryFee(new BigDecimal("2.00")));
    }

    @Test
    void equalPeakStartAndEndIsCurrentlyTreatedAsAlwaysPeak() {
        PeakHourPricingStrategy strategy = timedPeakStrategy(
                LocalTime.of(12, 0),
                LocalTime.of(12, 0),
                new LocalTime[]{LocalTime.of(9, 0)});

        assertEquals(new BigDecimal("3.000"),
                strategy.adjustDeliveryFee(new BigDecimal("2.00")));
    }

    @Test
    void peakHourStrategyRejectsNegativeMultiplier() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new PeakHourPricingStrategy(
                        mock(TimeProvider.class),
                        LocalTime.of(17, 0),
                        LocalTime.of(20, 0),
                        new BigDecimal("-1.5")));

        assertEquals("Multiplier cannot be negative", exception.getMessage());
    }

    @Test
    void peakHourLegacyConstructorAlwaysUsesOneAndAHalfMultiplier() {
        PeakHourPricingStrategy strategy = new PeakHourPricingStrategy();

        assertEquals(new BigDecimal("3.750"),
                strategy.adjustDeliveryFee(new BigDecimal("2.50")));
    }

    @Test
    void configurablePeakHourConstructorRejectsNullDependencies() {
        TimeProvider timeProvider = mock(TimeProvider.class);

        assertThrows(NullPointerException.class,
                () -> new PeakHourPricingStrategy(
                        null, LocalTime.of(17, 0), LocalTime.of(20, 0), new BigDecimal("1.5")));
        assertThrows(NullPointerException.class,
                () -> new PeakHourPricingStrategy(
                        timeProvider, null, LocalTime.of(20, 0), new BigDecimal("1.5")));
        assertThrows(NullPointerException.class,
                () -> new PeakHourPricingStrategy(
                        timeProvider, LocalTime.of(17, 0), null, new BigDecimal("1.5")));
        assertThrows(NullPointerException.class,
                () -> new PeakHourPricingStrategy(
                        timeProvider, LocalTime.of(17, 0), LocalTime.of(20, 0), null));
    }

    private static ScheduledOrder scheduledOrder(java.time.LocalDateTime scheduledFor) {
        return new ScheduledOrder(
                21L,
                31L,
                Collections.singletonList(
                        new OrderItem(11L, "Soup", new BigDecimal("3.25"), 1)),
                new Address("Main St", "Test City", 32.0, 35.0),
                scheduledFor);
    }

    private static PeakHourPricingStrategy timedPeakStrategy(
            LocalTime peakStart,
            LocalTime peakEnd,
            LocalTime[] times) {
        TimeProvider timeProvider = mock(TimeProvider.class);
        when(timeProvider.now()).thenReturn(LocalDateTime.of(
                2026, 1, 15,
                times[0].getHour(),
                times[0].getMinute()));
        return new PeakHourPricingStrategy(
                timeProvider,
                peakStart,
                peakEnd,
                new BigDecimal("1.5"));
    }
}

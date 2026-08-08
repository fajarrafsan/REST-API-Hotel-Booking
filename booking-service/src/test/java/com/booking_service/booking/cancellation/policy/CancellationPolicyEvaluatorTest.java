package com.booking_service.booking.cancellation.policy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.booking_service.booking.cancellation.model.RefundStatus;
import com.booking_service.booking.model.Booking;
import com.booking_service.booking.model.BookingNight;
import com.booking_service.booking.model.BookingStatus;
import com.booking_service.booking.model.PaymentStatus;

class CancellationPolicyEvaluatorTest {

    private CancellationPolicyEvaluator evaluator;

    @BeforeEach
    void setUp() {
        evaluator = new CancellationPolicyEvaluator();
    }

    @Test
    void unpaidCancel_requiresNoRefund() {
        Booking booking = baseBooking(PaymentStatus.UNPAID, LocalDate.now().plusDays(10));

        CancellationPolicyEvaluation result = evaluator.evaluate(booking, refundableSnapshot());

        assertFalse(result.isRefundable());
        assertEquals(0, result.getRefundAmount().compareTo(BigDecimal.ZERO));
        assertEquals(RefundStatus.NOT_REQUIRED, result.getRefundStatus());
    }

    @Test
    void paidRefundableWithinFreeWindow_fullRefund() {
        Booking booking = baseBooking(PaymentStatus.PAID, LocalDate.now().plusDays(10));

        CancellationPolicyEvaluation result = evaluator.evaluate(booking, refundableSnapshot());

        assertTrue(result.isRefundable());
        assertEquals(0, result.getRefundAmount().compareTo(new BigDecimal("1000000")));
        assertEquals(0, result.getCancellationFeeAmount().compareTo(BigDecimal.ZERO));
        assertEquals(RefundStatus.PENDING, result.getRefundStatus());
    }

    @Test
    void percentWithNullFeeValue_treatedAsFullForfeit() {
        Booking booking = baseBooking(PaymentStatus.PAID, LocalDate.now().plusDays(1));
        CancellationPolicySnapshot percentNull = CancellationPolicySnapshot.builder()
                .refundable(true)
                .freeCancelDays(3)
                .feeType("PERCENT")
                .feeValue(null)
                .build();

        CancellationPolicyEvaluation result = evaluator.evaluate(booking, percentNull);

        assertFalse(result.isRefundable());
        assertEquals(0, result.getRefundAmount().compareTo(BigDecimal.ZERO));
        assertEquals(RefundStatus.NOT_REQUIRED, result.getRefundStatus());
    }

    @Test
    void paidNonRefundable_orAfterCutoff_zeroRefund() {
        Booking nonRefundableBooking = baseBooking(PaymentStatus.PAID, LocalDate.now().plusDays(10));
        CancellationPolicySnapshot nonRefundable = CancellationPolicySnapshot.builder()
                .refundable(false)
                .freeCancelDays(3)
                .feeType("FULL")
                .build();

        CancellationPolicyEvaluation nonRefundableResult =
                evaluator.evaluate(nonRefundableBooking, nonRefundable);
        assertFalse(nonRefundableResult.isRefundable());
        assertEquals(0, nonRefundableResult.getRefundAmount().compareTo(BigDecimal.ZERO));
        assertEquals(RefundStatus.NOT_REQUIRED, nonRefundableResult.getRefundStatus());

        Booking afterCutoff = baseBooking(PaymentStatus.PAID, LocalDate.now().plusDays(1));
        CancellationPolicyEvaluation afterCutoffResult =
                evaluator.evaluate(afterCutoff, refundableSnapshot());
        assertFalse(afterCutoffResult.isRefundable());
        assertEquals(0, afterCutoffResult.getRefundAmount().compareTo(BigDecimal.ZERO));
        assertEquals(RefundStatus.NOT_REQUIRED, afterCutoffResult.getRefundStatus());
    }

    private CancellationPolicySnapshot refundableSnapshot() {
        return CancellationPolicySnapshot.builder()
                .refundable(true)
                .freeCancelDays(3)
                .feeType("FULL")
                .feeValue(BigDecimal.ZERO)
                .build();
    }

    private Booking baseBooking(PaymentStatus paymentStatus, LocalDate checkIn) {
        Booking booking = Booking.builder()
                .id(1L)
                .bookingCode("BK-TEST")
                .userId(1L)
                .hotelId(1L)
                .roomId(1L)
                .checkInDate(checkIn)
                .checkOutDate(checkIn.plusDays(2))
                .adultCount(2)
                .childCount(0)
                .nightsCount(2)
                .currency("IDR")
                .subtotalAmount(new BigDecimal("1000000"))
                .taxAmount(BigDecimal.ZERO)
                .serviceFeeAmount(BigDecimal.ZERO)
                .discountAmount(BigDecimal.ZERO)
                .totalAmount(new BigDecimal("1000000"))
                .status(BookingStatus.CONFIRMED)
                .paymentStatus(paymentStatus)
                .nights(List.of(
                        BookingNight.builder()
                                .stayDate(checkIn)
                                .pricePerNight(new BigDecimal("500000"))
                                .build(),
                        BookingNight.builder()
                                .stayDate(checkIn.plusDays(1))
                                .pricePerNight(new BigDecimal("500000"))
                                .build()))
                .build();
        return booking;
    }
}

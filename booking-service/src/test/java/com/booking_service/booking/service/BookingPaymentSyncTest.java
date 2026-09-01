package com.booking_service.booking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.booking_service.booking.dto.request.SyncBookingPaymentRequest;
import com.booking_service.booking.model.Booking;
import com.booking_service.booking.model.BookingStatus;
import com.booking_service.booking.model.PaymentStatus;
import com.booking_service.booking.repository.BookingRepository;

/**
 * A payment event must never rewrite a stay that already happened.
 *
 * <p>Cancelling the abandoned online payment of a booking that had been settled
 * at the front desk used to flip {@code CHECKED_OUT} back to {@code CANCELLED}
 * and release the nights the guest had already slept.
 */
class BookingPaymentSyncTest {

    private final BookingRepository bookingRepository = mock(BookingRepository.class);

    /**
     * Only the repository is exercised on this path; the other collaborators are
     * left null on purpose, so any inventory release or event publish would fail
     * the test with a NullPointerException instead of passing silently.
     */
    private final BookingServiceImpl service =
            new BookingServiceImpl(bookingRepository, null, null, null, null, null, null, null);

    @Test
    void cancelledPaymentDoesNotUnbookACompletedStay() {
        Booking booking = stay(BookingStatus.CHECKED_OUT, PaymentStatus.PAID);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(call -> call.getArgument(0));

        service.syncPaymentStatus(1L, SyncBookingPaymentRequest.builder()
                .bookingStatus("CANCELLED")
                .paymentStatus("CANCELLED")
                .cancelledAt(LocalDateTime.now())
                .build());

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CHECKED_OUT);
        assertThat(booking.getCancelledAt()).isNull();
        assertThat(booking.getCheckedOutAt()).isNotNull();
        assertThat(booking.getPaymentStatus()).isEqualTo(PaymentStatus.CANCELLED);
    }

    @Test
    void latePaymentIsRecordedForAGuestAlreadyCheckedIn() {
        Booking booking = stay(BookingStatus.CHECKED_IN, PaymentStatus.UNPAID);
        booking.setConfirmedAt(null);
        when(bookingRepository.findById(2L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(call -> call.getArgument(0));

        LocalDateTime paidAt = LocalDateTime.now();
        service.syncPaymentStatus(2L, SyncBookingPaymentRequest.builder()
                .bookingStatus("CONFIRMED")
                .paymentStatus("PAID")
                .paidAt(paidAt)
                .build());

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CHECKED_IN);
        assertThat(booking.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(booking.getConfirmedAt()).isEqualTo(paidAt);
        assertThat(booking.getHoldExpiresAt()).isNull();
    }

    private Booking stay(BookingStatus status, PaymentStatus paymentStatus) {
        Booking booking = new Booking();
        booking.setId(1L);
        booking.setBookingCode("BK-TEST-0001");
        booking.setStatus(status);
        booking.setPaymentStatus(paymentStatus);
        booking.setConfirmedAt(LocalDateTime.now().minusHours(3));
        booking.setCheckedInAt(LocalDateTime.now().minusHours(2));
        if (status == BookingStatus.CHECKED_OUT) {
            booking.setCheckedOutAt(LocalDateTime.now().minusHours(1));
        }
        return booking;
    }
}

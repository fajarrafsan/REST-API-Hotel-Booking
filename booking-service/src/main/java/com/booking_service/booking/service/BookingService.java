package com.booking_service.booking.service;

import java.util.List;

import com.booking_service.booking.dto.BookingResponse;
import com.booking_service.booking.dto.CheckInRequest;
import com.booking_service.booking.dto.ConfirmBookingRequest;
import com.booking_service.booking.dto.CreateBookingRequest;
import com.booking_service.booking.dto.request.SyncBookingPaymentRequest;

public interface BookingService {
    BookingResponse create(CreateBookingRequest request);

    BookingResponse getById(Long bookingId);

    /**
     * Same lookup as {@link #getById(Long)} but without the ownership check,
     * for service-to-service calls that carry no end-user identity.
     */
    BookingResponse getByIdInternal(Long bookingId);

    BookingResponse getByCode(String bookingCode);

    List<BookingResponse> getByUserId(Long userId);

    /**
     * System-wide booking list for the admin console, newest first, optionally
     * narrowed to a single {@link com.booking_service.booking.model.BookingStatus}.
     * Access is gated to ADMIN by the {@code /api/admin/**} security rule.
     */
    List<BookingResponse> getAll(String status);

    BookingResponse confirm(Long bookingId, ConfirmBookingRequest request);

    BookingResponse cancel(Long bookingId);

    BookingResponse checkIn(Long bookingId, CheckInRequest request);

    BookingResponse checkOut(Long bookingId);

    void cancelExpiredBookings();

    /** Marks CONFIRMED bookings past check-out (never checked in) as NO_SHOW. */
    void markNoShowBookings();

    void syncPaymentStatus(Long bookingId, SyncBookingPaymentRequest request);
}

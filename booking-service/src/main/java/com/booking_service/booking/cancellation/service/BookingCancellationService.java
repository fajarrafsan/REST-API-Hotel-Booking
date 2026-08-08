package com.booking_service.booking.cancellation.service;

import com.booking_service.booking.cancellation.dto.request.CreateBookingCancellationRequest;
import com.booking_service.booking.cancellation.dto.request.CreateBookingRefundRequest;
import com.booking_service.booking.cancellation.dto.request.MarkBookingRefundFailedRequest;
import com.booking_service.booking.cancellation.dto.request.MarkBookingRefundSuccessRequest;
import com.booking_service.booking.cancellation.dto.response.BookingCancellationResponse;
import com.booking_service.booking.cancellation.dto.response.BookingRefundResponse;

import java.util.List;

public interface BookingCancellationService {

    BookingCancellationResponse cancelBooking(Long bookingId, CreateBookingCancellationRequest request);

    BookingCancellationResponse getByBookingId(Long bookingId);

    BookingCancellationResponse getById(Long cancellationId);

    List<BookingCancellationResponse> getAll();

    List<BookingCancellationResponse> getByStatus(String status);

    BookingRefundResponse createRefund(Long cancellationId, CreateBookingRefundRequest request);

    BookingRefundResponse getRefundByCode(String refundCode);

    List<BookingRefundResponse> getAllRefunds();

    List<BookingRefundResponse> getRefundsByStatus(String status);

    BookingRefundResponse markRefundSuccess(Long refundId, MarkBookingRefundSuccessRequest request);

    BookingRefundResponse markRefundFailed(Long refundId, MarkBookingRefundFailedRequest request);
}
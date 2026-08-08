package com.booking_service.booking.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.booking_service.booking.cancellation.dto.request.CreateBookingCancellationRequest;
import com.booking_service.booking.cancellation.dto.response.BookingCancellationResponse;
import com.booking_service.booking.cancellation.service.BookingCancellationService;
import com.booking_service.common.ApiResponse;
import com.booking_service.common.ResponseFactory;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingCancellationController {

        private final BookingCancellationService bookingCancellationService;

        @PostMapping("/{bookingId}/cancel")
        public ResponseEntity<ApiResponse<BookingCancellationResponse>> cancel(
                        @PathVariable Long bookingId,
                        @Valid @RequestBody(required = false) CreateBookingCancellationRequest request) {
                log.info("[BookingCancellationController] REST request to cancel booking ID: {}", bookingId);
                CreateBookingCancellationRequest safeRequest = request != null
                                ? request
                                : CreateBookingCancellationRequest.builder().build();
                BookingCancellationResponse response = bookingCancellationService.cancelBooking(bookingId, safeRequest);
                log.info("[BookingCancellationController] Successfully cancelled booking ID: {}", bookingId);
                return ResponseFactory.ok("Booking cancelled successfully", response);
        }

        @GetMapping("/{bookingId}/cancellation")
        public ResponseEntity<ApiResponse<BookingCancellationResponse>> getCancellation(
                        @PathVariable Long bookingId) {
                log.info("[BookingCancellationController] REST request to fetch cancellation record for booking ID: {}",
                                bookingId);
                BookingCancellationResponse response = bookingCancellationService.getByBookingId(bookingId);
                log.info("[BookingCancellationController] Successfully retrieved cancellation record ID: {} for booking ID: {}",
                                response.getId(), bookingId);
                return ResponseFactory.ok("Cancellation retrieved successfully", response);
        }
}

package com.booking_service.booking.controller.internal;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.booking_service.booking.dto.BookingResponse;
import com.booking_service.booking.dto.request.SyncBookingPaymentRequest;
import com.booking_service.booking.service.BookingService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/internal/bookings")
@RequiredArgsConstructor
public class BookingInternalController {

    private final BookingService bookingService;

    /**
     * Full booking detail including nights and guests, used by invoice-service
     * to build the immutable snapshot of what the guest was charged.
     */
    @GetMapping("/{bookingId}")
    public ResponseEntity<BookingResponse> getBooking(@PathVariable Long bookingId) {
        return ResponseEntity.ok(bookingService.getByIdInternal(bookingId));
    }

    @PostMapping("/{bookingId}/payment-sync")
    public ResponseEntity<Void> syncPaymentStatus(
            @PathVariable Long bookingId,
            @RequestBody SyncBookingPaymentRequest request
    ) {
        bookingService.syncPaymentStatus(bookingId, request);
        return ResponseEntity.ok().build();
    }
}

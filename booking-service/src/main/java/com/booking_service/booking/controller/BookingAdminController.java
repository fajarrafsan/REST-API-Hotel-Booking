package com.booking_service.booking.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.booking_service.booking.dto.BookingResponse;
import com.booking_service.booking.dto.CheckInRequest;
import com.booking_service.booking.dto.ConfirmBookingRequest;
import com.booking_service.booking.service.BookingService;
import com.booking_service.common.ApiResponse;
import com.booking_service.common.ResponseFactory;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/admin/bookings")
@RequiredArgsConstructor
public class BookingAdminController {

    private final BookingService bookingService;

    @PostMapping("/{bookingId}/confirm")
    public ResponseEntity<ApiResponse<BookingResponse>> confirm(
            @PathVariable Long bookingId,
            @RequestBody(required = false) ConfirmBookingRequest request
    ) {
        log.info("[BookingAdminController] Received request to confirm booking ID: {}", bookingId);
        
        BookingResponse response = bookingService.confirm(bookingId, request);
        
        log.info("[BookingAdminController] Successfully confirmed booking ID: {}", bookingId);
        return ResponseFactory.ok("Booking confirmed successfully", response);
    }

    @PostMapping("/{bookingId}/check-in")
    public ResponseEntity<ApiResponse<BookingResponse>> checkIn(
            @PathVariable Long bookingId,
            @Valid @RequestBody CheckInRequest request
    ) {
        log.info("[BookingAdminController] Received request to check-in booking ID: {} with assigned room unit ID: {}", 
                bookingId, request.getAssignedRoomUnitId());
        
        BookingResponse response = bookingService.checkIn(bookingId, request);
        
        log.info("[BookingAdminController] Successfully checked-in booking ID: {}", bookingId);
        return ResponseFactory.ok("Booking checked in successfully", response);
    }

    @PostMapping("/{bookingId}/check-out")
    public ResponseEntity<ApiResponse<BookingResponse>> checkOut(@PathVariable Long bookingId) {
        log.info("[BookingAdminController] Received request to check-out booking ID: {}", bookingId);
        
        BookingResponse response = bookingService.checkOut(bookingId);
        
        log.info("[BookingAdminController] Successfully checked-out booking ID: {}", bookingId);
        return ResponseFactory.ok("Booking checked out successfully", response);
    }
}

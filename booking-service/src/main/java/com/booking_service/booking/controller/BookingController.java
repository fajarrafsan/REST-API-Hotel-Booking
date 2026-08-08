package com.booking_service.booking.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.booking_service.booking.dto.BookingResponse;
import com.booking_service.booking.dto.CreateBookingRequest;
import com.booking_service.booking.service.BookingService;
import com.booking_service.common.ApiResponse;
import com.booking_service.common.ResponseFactory;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;


@Slf4j
@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @PostMapping
    public ResponseEntity<ApiResponse<BookingResponse>> create(@Valid @RequestBody CreateBookingRequest request) {
        log.info("[BookingController] Received request to create new booking for user ID: {} and room ID: {}",
                request.getUserId(), request.getRoomId());

        BookingResponse response = bookingService.create(request);

        log.info("[BookingController] Successfully created booking with code: {}", response.getBookingCode());
        return ResponseFactory.created("Booking created successfully", response);
    }

    @GetMapping("/{bookingId}")
    public ResponseEntity<ApiResponse<BookingResponse>> getById(@PathVariable Long bookingId) {
        log.info("[BookingController] Received request to fetch booking by ID: {}", bookingId);

        BookingResponse response = bookingService.getById(bookingId);

        log.debug("[BookingController] Successfully retrieved booking ID: {}", bookingId);
        return ResponseFactory.ok("Booking retrieved successfully", response);
    }

    @GetMapping("/code/{bookingCode}")
    public ResponseEntity<ApiResponse<BookingResponse>> getByCode(@PathVariable String bookingCode) {
        log.info("[BookingController] Received request to fetch booking by code: {}", bookingCode);

        BookingResponse response = bookingService.getByCode(bookingCode);

        log.debug("[BookingController] Successfully retrieved booking with code: {}", bookingCode);
        return ResponseFactory.ok("Booking retrieved successfully", response);
    }
}

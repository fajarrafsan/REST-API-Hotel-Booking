package com.booking_service.booking.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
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
import com.common.security.jwt.UserPrincipal;

import java.util.List;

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
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<BookingResponse>> create(@Valid @RequestBody CreateBookingRequest request) {
        Long userId = currentUserId();
        request.setUserId(userId);
        log.info("[BookingController] Received request to create new booking for authenticated user ID: {} and room ID: {}",
                userId, request.getRoomId());

        BookingResponse response = bookingService.create(request);

        log.info("[BookingController] Successfully created booking with code: {}", response.getBookingCode());
        return ResponseFactory.created("Booking created successfully", response);
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<List<BookingResponse>>> getMyBookings() {
        Long userId = currentUserId();
        log.info("[BookingController] Received request to fetch bookings for authenticated user ID: {}", userId);

        List<BookingResponse> response = bookingService.getByUserId(userId);

        log.debug("[BookingController] Found {} bookings for user ID: {}", response.size(), userId);
        return ResponseFactory.ok("Bookings retrieved successfully", response);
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

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal) {
            return principal.getUserId();
        }
        throw new AccessDeniedException("User is not authenticated");
    }
}

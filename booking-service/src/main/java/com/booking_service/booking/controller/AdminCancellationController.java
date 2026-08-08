package com.booking_service.booking.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.booking_service.booking.cancellation.dto.response.BookingCancellationResponse;
import com.booking_service.booking.cancellation.service.BookingCancellationService;
import com.booking_service.common.ApiResponse;
import com.booking_service.common.ResponseFactory;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/admin/cancellations")
@RequiredArgsConstructor
public class AdminCancellationController {

    private final BookingCancellationService bookingCancellationService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<BookingCancellationResponse>>> list(
            @RequestParam(required = false) String status
    ) {
        log.info("[AdminCancellationController] REST request to fetch all cancellations. Status filter: {}", status);
        List<BookingCancellationResponse> response = status == null || status.isBlank()
                ? bookingCancellationService.getAll()
                : bookingCancellationService.getByStatus(status);
        log.info("[AdminCancellationController] Successfully retrieved {} cancellations", response.size());
        return ResponseFactory.ok("Cancellations retrieved successfully", response);
    }
}

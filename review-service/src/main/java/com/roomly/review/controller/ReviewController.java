package com.roomly.review.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.roomly.review.dto.request.CreateReviewRequest;
import com.roomly.review.dto.response.RatingSummaryResponse;
import com.roomly.review.dto.response.ReviewResponse;
import com.roomly.review.service.ReviewService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping("/api/reviews")
    public ResponseEntity<ReviewResponse> create(@Valid @RequestBody CreateReviewRequest request) {
        log.info("[ReviewController] Create review for bookingId={}", request.getBookingId());
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.create(request));
    }

    @GetMapping("/api/reviews/me")
    public ResponseEntity<Page<ReviewResponse>> listMine(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(reviewService.listMine(pageable));
    }

    @GetMapping("/api/reviews/{id}")
    public ResponseEntity<ReviewResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(reviewService.getById(id));
    }

    @GetMapping("/api/hotels/{hotelId}/reviews")
    public ResponseEntity<Page<ReviewResponse>> listByHotel(
            @PathVariable Long hotelId,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(reviewService.listByHotel(hotelId, pageable));
    }

    @GetMapping("/api/rooms/{roomId}/reviews")
    public ResponseEntity<Page<ReviewResponse>> listByRoom(
            @PathVariable Long roomId,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(reviewService.listByRoom(roomId, pageable));
    }

    @GetMapping("/api/hotels/{hotelId}/rating-summary")
    public ResponseEntity<RatingSummaryResponse> hotelSummary(@PathVariable Long hotelId) {
        return ResponseEntity.ok(reviewService.getHotelSummary(hotelId));
    }

    @GetMapping("/api/rooms/{roomId}/rating-summary")
    public ResponseEntity<RatingSummaryResponse> roomSummary(@PathVariable Long roomId) {
        return ResponseEntity.ok(reviewService.getRoomSummary(null, roomId));
    }
}

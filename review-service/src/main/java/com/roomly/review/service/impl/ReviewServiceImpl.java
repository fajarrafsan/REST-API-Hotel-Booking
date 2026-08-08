package com.roomly.review.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.common.messaging.EventType;
import com.common.security.jwt.UserPrincipal;
import com.roomly.review.client.BookingInternalClient;
import com.roomly.review.client.dto.BookingSnapshotResponse;
import com.roomly.review.dto.request.CreateReviewRequest;
import com.roomly.review.dto.response.RatingSummaryResponse;
import com.roomly.review.dto.response.ReviewResponse;
import com.roomly.review.event.ReviewEventPublisher;
import com.roomly.review.exception.BadRequestException;
import com.roomly.review.exception.ResourceNotFoundException;
import com.roomly.review.mapper.ReviewMapper;
import com.roomly.review.model.Review;
import com.roomly.review.model.ReviewStatus;
import com.roomly.review.model.ReviewSummary;
import com.roomly.review.repository.ReviewRepository;
import com.roomly.review.repository.ReviewSummaryRepository;
import com.roomly.review.service.ReviewService;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;
    private final ReviewSummaryRepository reviewSummaryRepository;
    private final BookingInternalClient bookingInternalClient;
    private final ReviewMapper reviewMapper;
    private final ReviewEventPublisher reviewEventPublisher;

    @Override
    @Transactional
    public ReviewResponse create(CreateReviewRequest request) {
        UserPrincipal principal = requirePrincipal();
        if (!"CUSTOMER".equalsIgnoreCase(principal.getRole())) {
            throw new AccessDeniedException("Only customers can create reviews");
        }

        BookingSnapshotResponse booking = loadBooking(request.getBookingId());

        if (!"CHECKED_OUT".equalsIgnoreCase(booking.getStatus())) {
            throw new BadRequestException("Review is only allowed after checkout");
        }
        if (booking.getUserId() == null || !booking.getUserId().equals(principal.getUserId())) {
            throw new AccessDeniedException("You can only review your own bookings");
        }
        if (booking.getHotelId() == null || booking.getRoomId() == null) {
            throw new BadRequestException("Booking is missing hotel/room references");
        }
        if (reviewRepository.existsByBookingId(booking.getId())) {
            throw new BadRequestException("A review already exists for this booking");
        }

        Review review = Review.builder()
                .reviewCode(generateReviewCode())
                .bookingId(booking.getId())
                .userId(principal.getUserId())
                .hotelId(booking.getHotelId())
                .roomId(booking.getRoomId())
                .rating(request.getRating())
                .title(request.getTitle())
                .comment(request.getComment())
                .status(ReviewStatus.APPROVED)
                .isVerifiedStay(true)
                .isAnonymous(Boolean.TRUE.equals(request.getIsAnonymous()))
                .helpfulCount(0)
                .build();

        Review saved = reviewRepository.save(review);
        recalculateHotelSummary(saved.getHotelId());
        recalculateRoomSummary(saved.getHotelId(), saved.getRoomId());
        reviewEventPublisher.publish(EventType.REVIEW_CREATED, saved);

        log.info("[ReviewService] Created review {} for booking {}", saved.getReviewCode(), saved.getBookingId());
        return reviewMapper.toResponseForOwner(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ReviewResponse getById(Long id) {
        Review review = getReviewOrThrow(id);
        UserPrincipal principal = currentPrincipalOrNull();

        boolean admin = principal != null && "ADMIN".equalsIgnoreCase(principal.getRole());
        boolean owner = principal != null && review.getUserId().equals(principal.getUserId());

        // Public-ish: APPROVED visible to anyone; non-APPROVED only to owner/admin
        if (!admin && !owner && review.getStatus() != ReviewStatus.APPROVED) {
            throw new ResourceNotFoundException("Review not found with id: " + id);
        }
        return owner || admin ? reviewMapper.toResponseForOwner(review) : reviewMapper.toResponse(review);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReviewResponse> listMine(Pageable pageable) {
        UserPrincipal principal = requirePrincipal();
        return reviewRepository.findByUserIdOrderByCreatedAtDesc(principal.getUserId(), pageable)
                .map(reviewMapper::toResponseForOwner);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReviewResponse> listByHotel(Long hotelId, Pageable pageable) {
        return reviewRepository
                .findByHotelIdAndStatusOrderByCreatedAtDesc(hotelId, ReviewStatus.APPROVED, pageable)
                .map(reviewMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReviewResponse> listByRoom(Long roomId, Pageable pageable) {
        return reviewRepository
                .findByRoomIdAndStatusOrderByCreatedAtDesc(roomId, ReviewStatus.APPROVED, pageable)
                .map(reviewMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public RatingSummaryResponse getHotelSummary(Long hotelId) {
        return reviewSummaryRepository.findByHotelIdAndRoomIdIsNull(hotelId)
                .map(reviewMapper::toSummaryResponse)
                .orElseGet(() -> emptySummary(hotelId, null));
    }

    @Override
    @Transactional(readOnly = true)
    public RatingSummaryResponse getRoomSummary(Long hotelId, Long roomId) {
        // Prefer hotel+room lookup; fall back to room-only for /rooms/{id}/rating-summary
        if (hotelId != null) {
            return reviewSummaryRepository.findByHotelIdAndRoomId(hotelId, roomId)
                    .map(reviewMapper::toSummaryResponse)
                    .orElseGet(() -> emptySummary(hotelId, roomId));
        }
        return reviewSummaryRepository.findFirstByRoomId(roomId)
                .map(reviewMapper::toSummaryResponse)
                .orElseGet(() -> emptySummary(null, roomId));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReviewResponse> adminList(Pageable pageable) {
        requireAdmin();
        return reviewRepository.findAllByOrderByCreatedAtDesc(pageable)
                .map(reviewMapper::toResponseForOwner);
    }

    @Override
    @Transactional
    public ReviewResponse hide(Long id) {
        requireAdmin();
        Review review = getReviewOrThrow(id);
        if (review.getStatus() == ReviewStatus.HIDDEN) {
            return reviewMapper.toResponseForOwner(review);
        }
        review.setStatus(ReviewStatus.HIDDEN);
        Review saved = reviewRepository.save(review);
        recalculateHotelSummary(saved.getHotelId());
        recalculateRoomSummary(saved.getHotelId(), saved.getRoomId());
        reviewEventPublisher.publish(EventType.REVIEW_HIDDEN, saved);
        return reviewMapper.toResponseForOwner(saved);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        requireAdmin();
        Review review = getReviewOrThrow(id);
        Long hotelId = review.getHotelId();
        Long roomId = review.getRoomId();
        reviewRepository.delete(review);
        recalculateHotelSummary(hotelId);
        recalculateRoomSummary(hotelId, roomId);
        reviewEventPublisher.publish(EventType.REVIEW_DELETED, review);
        log.info("[ReviewService] Deleted review id={}", id);
    }

    private void recalculateHotelSummary(Long hotelId) {
        List<ReviewRepository.RatingCount> counts = reviewRepository
                .countByHotelAndStatusGrouped(hotelId, ReviewStatus.APPROVED);
        ReviewSummary summary = reviewSummaryRepository.findByHotelIdAndRoomIdIsNull(hotelId)
                .orElseGet(() -> ReviewSummary.builder().hotelId(hotelId).roomId(null).build());
        applyCounts(summary, counts);
        reviewSummaryRepository.save(summary);
    }

    private void recalculateRoomSummary(Long hotelId, Long roomId) {
        List<ReviewRepository.RatingCount> counts = reviewRepository
                .countByHotelRoomAndStatusGrouped(hotelId, roomId, ReviewStatus.APPROVED);
        ReviewSummary summary = reviewSummaryRepository.findByHotelIdAndRoomId(hotelId, roomId)
                .orElseGet(() -> ReviewSummary.builder().hotelId(hotelId).roomId(roomId).build());
        applyCounts(summary, counts);
        reviewSummaryRepository.save(summary);
    }

    private void applyCounts(ReviewSummary summary, List<ReviewRepository.RatingCount> counts) {
        int r1 = 0, r2 = 0, r3 = 0, r4 = 0, r5 = 0;
        long total = 0;
        long weighted = 0;
        for (ReviewRepository.RatingCount row : counts) {
            int rating = row.getRating() == null ? 0 : row.getRating();
            long cnt = row.getCnt() == null ? 0L : row.getCnt();
            total += cnt;
            weighted += (long) rating * cnt;
            switch (rating) {
                case 1 -> r1 = (int) cnt;
                case 2 -> r2 = (int) cnt;
                case 3 -> r3 = (int) cnt;
                case 4 -> r4 = (int) cnt;
                case 5 -> r5 = (int) cnt;
                default -> {
                }
            }
        }
        summary.setRating1Count(r1);
        summary.setRating2Count(r2);
        summary.setRating3Count(r3);
        summary.setRating4Count(r4);
        summary.setRating5Count(r5);
        summary.setTotalReviews((int) total);
        summary.setAverageRating(total == 0
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.valueOf(weighted)
                        .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP));
    }

    private BookingSnapshotResponse loadBooking(Long bookingId) {
        try {
            BookingSnapshotResponse booking = bookingInternalClient.getBookingById(bookingId);
            if (booking == null || booking.getId() == null) {
                throw new ResourceNotFoundException("Booking not found with id: " + bookingId);
            }
            return booking;
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException("Booking not found with id: " + bookingId);
        } catch (FeignException ex) {
            log.error("[ReviewService] Failed to load booking {}: {}", bookingId, ex.getMessage());
            throw new BadRequestException("Unable to verify booking for review");
        }
    }

    private Review getReviewOrThrow(Long id) {
        return reviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found with id: " + id));
    }

    private RatingSummaryResponse emptySummary(Long hotelId, Long roomId) {
        return RatingSummaryResponse.builder()
                .hotelId(hotelId)
                .roomId(roomId)
                .totalReviews(0)
                .averageRating(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .rating1Count(0)
                .rating2Count(0)
                .rating3Count(0)
                .rating4Count(0)
                .rating5Count(0)
                .updatedAt(null)
                .build();
    }

    private String generateReviewCode() {
        return "RV-" + java.time.LocalDate.now().toString().replace("-", "")
                + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

    private UserPrincipal currentPrincipalOrNull() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            return null;
        }
        return principal;
    }

    private UserPrincipal requirePrincipal() {
        UserPrincipal principal = currentPrincipalOrNull();
        if (principal == null) {
            throw new AccessDeniedException("User is not authenticated");
        }
        return principal;
    }

    private void requireAdmin() {
        UserPrincipal principal = requirePrincipal();
        if (!"ADMIN".equalsIgnoreCase(principal.getRole())) {
            throw new AccessDeniedException("Admin role required");
        }
    }
}

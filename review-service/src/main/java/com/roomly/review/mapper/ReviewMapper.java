package com.roomly.review.mapper;

import org.springframework.stereotype.Component;

import com.roomly.review.dto.response.RatingSummaryResponse;
import com.roomly.review.dto.response.ReviewResponse;
import com.roomly.review.model.Review;
import com.roomly.review.model.ReviewSummary;

@Component
public class ReviewMapper {

    public ReviewResponse toResponse(Review review) {
        boolean anonymous = Boolean.TRUE.equals(review.getIsAnonymous());
        return ReviewResponse.builder()
                .id(review.getId())
                .reviewCode(review.getReviewCode())
                .bookingId(review.getBookingId())
                .userId(anonymous ? null : review.getUserId())
                .hotelId(review.getHotelId())
                .roomId(review.getRoomId())
                .rating(review.getRating())
                .title(review.getTitle())
                .comment(review.getComment())
                .status(review.getStatus())
                .isVerifiedStay(review.getIsVerifiedStay())
                .isAnonymous(review.getIsAnonymous())
                .helpfulCount(review.getHelpfulCount())
                .createdAt(review.getCreatedAt())
                .updatedAt(review.getUpdatedAt())
                .build();
    }

    public ReviewResponse toResponseForOwner(Review review) {
        return ReviewResponse.builder()
                .id(review.getId())
                .reviewCode(review.getReviewCode())
                .bookingId(review.getBookingId())
                .userId(review.getUserId())
                .hotelId(review.getHotelId())
                .roomId(review.getRoomId())
                .rating(review.getRating())
                .title(review.getTitle())
                .comment(review.getComment())
                .status(review.getStatus())
                .isVerifiedStay(review.getIsVerifiedStay())
                .isAnonymous(review.getIsAnonymous())
                .helpfulCount(review.getHelpfulCount())
                .createdAt(review.getCreatedAt())
                .updatedAt(review.getUpdatedAt())
                .build();
    }

    public RatingSummaryResponse toSummaryResponse(ReviewSummary summary) {
        return RatingSummaryResponse.builder()
                .hotelId(summary.getHotelId())
                .roomId(summary.getRoomId())
                .totalReviews(summary.getTotalReviews())
                .averageRating(summary.getAverageRating())
                .rating1Count(summary.getRating1Count())
                .rating2Count(summary.getRating2Count())
                .rating3Count(summary.getRating3Count())
                .rating4Count(summary.getRating4Count())
                .rating5Count(summary.getRating5Count())
                .updatedAt(summary.getUpdatedAt())
                .build();
    }
}

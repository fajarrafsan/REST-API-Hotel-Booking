package com.roomly.review.dto.response;

import java.time.LocalDateTime;

import com.roomly.review.model.ReviewStatus;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ReviewResponse {
    private Long id;
    private String reviewCode;
    private Long bookingId;
    private Long userId;
    private Long hotelId;
    private Long roomId;
    private Integer rating;
    private String title;
    private String comment;
    private ReviewStatus status;
    private Boolean isVerifiedStay;
    private Boolean isAnonymous;
    private Integer helpfulCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

package com.roomly.review.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RatingSummaryResponse {
    private Long hotelId;
    private Long roomId;
    private Integer totalReviews;
    private BigDecimal averageRating;
    private Integer rating1Count;
    private Integer rating2Count;
    private Integer rating3Count;
    private Integer rating4Count;
    private Integer rating5Count;
    private LocalDateTime updatedAt;
}

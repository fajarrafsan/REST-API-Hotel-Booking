package com.roomly.review.event;

import java.util.HashMap;
import java.util.Map;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.common.messaging.DomainEvent;
import com.common.messaging.EventType;
import com.common.messaging.ReferenceType;
import com.roomly.review.model.Review;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReviewEventPublisher {

    private static final String SOURCE = "review-service";

    private final ApplicationEventPublisher applicationEventPublisher;

    public void publish(EventType eventType, Review review) {
        DomainEvent event = DomainEvent.of(eventType, ReferenceType.REVIEW, review.getId())
                .source(SOURCE)
                .recipientUserId(review.getUserId())
                .recipientHotelId(review.getHotelId())
                .data(toData(review))
                .build();

        log.debug("[ReviewEventPublisher] Queued {} for review {}", eventType, review.getReviewCode());
        applicationEventPublisher.publishEvent(event);
    }

    private Map<String, Object> toData(Review review) {
        Map<String, Object> data = new HashMap<>();
        data.put("reviewId", review.getId());
        data.put("reviewCode", review.getReviewCode());
        data.put("bookingId", review.getBookingId());
        data.put("userId", review.getUserId());
        data.put("hotelId", review.getHotelId());
        data.put("roomId", review.getRoomId());
        data.put("rating", review.getRating());
        data.put("status", review.getStatus());
        return data;
    }
}

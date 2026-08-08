package com.roomly.review.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.roomly.review.dto.request.CreateReviewRequest;
import com.roomly.review.dto.response.RatingSummaryResponse;
import com.roomly.review.dto.response.ReviewResponse;

public interface ReviewService {

    ReviewResponse create(CreateReviewRequest request);

    ReviewResponse getById(Long id);

    Page<ReviewResponse> listMine(Pageable pageable);

    Page<ReviewResponse> listByHotel(Long hotelId, Pageable pageable);

    Page<ReviewResponse> listByRoom(Long roomId, Pageable pageable);

    RatingSummaryResponse getHotelSummary(Long hotelId);

    RatingSummaryResponse getRoomSummary(Long hotelId, Long roomId);

    Page<ReviewResponse> adminList(Pageable pageable);

    ReviewResponse hide(Long id);

    void delete(Long id);
}

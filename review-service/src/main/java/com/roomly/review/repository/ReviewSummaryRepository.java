package com.roomly.review.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.roomly.review.model.ReviewSummary;

public interface ReviewSummaryRepository extends JpaRepository<ReviewSummary, Long> {

    Optional<ReviewSummary> findByHotelIdAndRoomIdIsNull(Long hotelId);

    Optional<ReviewSummary> findByHotelIdAndRoomId(Long hotelId, Long roomId);

    Optional<ReviewSummary> findFirstByRoomId(Long roomId);
}

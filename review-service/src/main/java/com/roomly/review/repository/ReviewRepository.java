package com.roomly.review.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.roomly.review.model.Review;
import com.roomly.review.model.ReviewStatus;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByBookingId(Long bookingId);

    Optional<Review> findByBookingId(Long bookingId);

    Page<Review> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Page<Review> findByHotelIdAndStatusOrderByCreatedAtDesc(Long hotelId, ReviewStatus status, Pageable pageable);

    Page<Review> findByRoomIdAndStatusOrderByCreatedAtDesc(Long roomId, ReviewStatus status, Pageable pageable);

    Page<Review> findAllByOrderByCreatedAtDesc(Pageable pageable);

    List<Review> findByHotelIdAndStatusAndRoomIdIsNotNull(Long hotelId, ReviewStatus status);

    List<Review> findByHotelIdAndRoomIdAndStatus(Long hotelId, Long roomId, ReviewStatus status);

    @Query("""
            SELECT r.rating AS rating, COUNT(r) AS cnt
            FROM Review r
            WHERE r.hotelId = :hotelId AND r.status = :status
            GROUP BY r.rating
            """)
    List<RatingCount> countByHotelAndStatusGrouped(@Param("hotelId") Long hotelId,
            @Param("status") ReviewStatus status);

    @Query("""
            SELECT r.rating AS rating, COUNT(r) AS cnt
            FROM Review r
            WHERE r.hotelId = :hotelId AND r.roomId = :roomId AND r.status = :status
            GROUP BY r.rating
            """)
    List<RatingCount> countByHotelRoomAndStatusGrouped(@Param("hotelId") Long hotelId,
            @Param("roomId") Long roomId,
            @Param("status") ReviewStatus status);

    interface RatingCount {
        Integer getRating();

        Long getCnt();
    }
}

package com.hotel_service.hotel.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.hotel_service.hotel.models.HotelStatus;
import com.hotel_service.hotel.models.HotelWishlist;

public interface HotelWishlistRepository extends JpaRepository<HotelWishlist, Long> {

    @Query("""
            SELECT w FROM HotelWishlist w
            JOIN FETCH w.hotel h
            WHERE w.userId = :userId
              AND h.status <> :deleted
            ORDER BY w.createdAt DESC, w.id DESC
            """)
    List<HotelWishlist> findByUserIdWithHotel(
            @Param("userId") Long userId,
            @Param("deleted") HotelStatus deleted);

    Optional<HotelWishlist> findByUserIdAndHotel_Id(Long userId, Long hotelId);

    boolean existsByUserIdAndHotel_Id(Long userId, Long hotelId);

    void deleteByUserIdAndHotel_Id(Long userId, Long hotelId);
}

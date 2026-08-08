package com.hotel_service.hotel.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.hotel_service.hotel.models.HotelImage;

public interface HotelImageRepository extends JpaRepository<HotelImage, Long> {

    List<HotelImage> findByHotelIdOrderByDisplayOrderAsc(Long hotelId);

    Optional<HotelImage> findByHotelIdAndIsPrimaryTrue(Long hotelId);

    Optional<HotelImage> findFirstByHotelIdAndFileHash(Long hotelId, String fileHash);

    Optional<HotelImage> findByHotelIdAndDisplayOrder(Long hotelId, Integer displayOrder);

    long countByHotelId(Long hotelId);

    long countByPublicId(String publicId);

    void deleteByHotelId(Long hotelId);
}

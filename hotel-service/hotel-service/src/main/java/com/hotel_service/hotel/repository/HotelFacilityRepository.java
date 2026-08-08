package com.hotel_service.hotel.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.hotel_service.hotel.models.HotelFacility;

public interface  HotelFacilityRepository extends JpaRepository<HotelFacility, Long> {
    List<HotelFacility> findByHotelId(Long hotelId);

    void deleteByHotelId(Long hotelId);

    boolean existsByHotelIdAndFacilityId(Long hotelId, Long facilityId);
    
    Optional<HotelFacility> findByHotelIdAndFacilityId(Long hotelId, Long facilityId);
}

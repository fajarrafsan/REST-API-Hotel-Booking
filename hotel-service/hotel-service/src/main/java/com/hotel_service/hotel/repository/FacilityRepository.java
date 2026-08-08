package com.hotel_service.hotel.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.hotel_service.hotel.models.Facility;
import com.hotel_service.hotel.models.FacilityStatus;

public interface FacilityRepository extends JpaRepository<Facility, Long> {
    Optional<Facility> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);

    List<Facility> findByStatus(FacilityStatus status);
}

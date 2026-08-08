package com.room_service.room.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.room_service.room.model.amenity.AmenityGroup;
import com.room_service.room.model.room_amenity.RoomAmenity;

public interface RoomAmenityRepository extends JpaRepository<RoomAmenity, Long> {

    List<RoomAmenity> findByRoom_IdOrderByDisplayOrderAsc(Long roomId);

    List<RoomAmenity> findByRoom_IdOrderByAmenity_AmenityGroupAscAmenity_DisplayOrderAsc(Long roomId);

    List<RoomAmenity> findByRoom_IdAndAmenity_AmenityGroupOrderByDisplayOrderAsc(Long roomId, AmenityGroup amenityGroup);

    boolean existsByRoom_IdAndAmenity_Id(Long roomId, Long amenityId);

    Optional<RoomAmenity> findByRoom_IdAndAmenity_Id(Long roomId, Long amenityId);

    void deleteByRoom_Id(Long roomId);

    void deleteByRoom_IdAndAmenity_Id(Long roomId, Long amenityId);
}

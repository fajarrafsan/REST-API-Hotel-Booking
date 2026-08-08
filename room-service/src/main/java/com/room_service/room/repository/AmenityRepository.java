package com.room_service.room.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.room_service.room.model.amenity.Amenity;
import com.room_service.room.model.amenity.AmenityGroup;
import com.room_service.room.model.amenity.AmenityStatus;

public interface AmenityRepository extends JpaRepository<Amenity, Long>{
    boolean existsByNameIgnoreCase(String name);
    Optional<Amenity> findByNameIgnoreCase(String name);
    List<Amenity> findByStatusOrderByAmenityGroupAscDisplayOrderAsc(AmenityStatus status);
    List<Amenity> findByStatusAndAmenityGroupOrderByDisplayOrderAsc(AmenityStatus status, AmenityGroup amenityGroup);

    @Query("SELECT COALESCE(MAX(a.displayOrder), 0) FROM Amenity a WHERE a.amenityGroup = :group")
    int findMaxDisplayOrderByAmenityGroup(@Param("group") AmenityGroup group);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Amenity a SET a.displayOrder = a.displayOrder + 1 WHERE a.amenityGroup = :group AND a.displayOrder >= :fromOrder")
    void shiftDisplayOrderUp(@Param("group") AmenityGroup group, @Param("fromOrder") int fromOrder);
}

package com.room_service.room.service.amenity;

import java.util.List;

import com.room_service.room.dto.amenity.AmenityGroupResponse;
import com.room_service.room.dto.amenity.AmenityResponse;
import com.room_service.room.dto.amenity.CreateAmenityRequest;
import com.room_service.room.dto.amenity.UpdateAmenityRequest;

public interface AmenityService {

    AmenityResponse create(CreateAmenityRequest request);

    List<AmenityResponse> getAll();

    List<AmenityResponse> getTop();

    List<AmenityGroupResponse> getGrouped();

    AmenityResponse getById(Long id);

    AmenityResponse update(Long id, UpdateAmenityRequest request);

    void delete(Long id);
}

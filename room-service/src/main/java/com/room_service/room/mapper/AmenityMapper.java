package com.room_service.room.mapper;

import org.springframework.stereotype.Component;

import com.room_service.room.dto.amenity.AmenityResponse;
import com.room_service.room.dto.amenity.CreateAmenityRequest;
import com.room_service.room.model.amenity.Amenity;
import com.room_service.room.model.amenity.AmenityStatus;

@Component
public class AmenityMapper {
    public Amenity toEntity(CreateAmenityRequest request) {
        return Amenity.builder()
                .name(request.getName())
                .icon(request.getIcon())
                .amenityGroup(request.getAmenityGroup())
                .description(request.getDescription())
                .displayOrder(request.getDisplayOrder())
                .status(AmenityStatus.ACTIVE)
                .build();
    }

    public AmenityResponse toResponse(Amenity amenity) {
        return AmenityResponse.builder()
                .id(amenity.getId())
                .name(amenity.getName())
                .icon(amenity.getIcon())
                .amenityGroup(amenity.getAmenityGroup())
                .description(amenity.getDescription())
                .displayOrder(amenity.getDisplayOrder())
                .status(amenity.getStatus())
                .createdAt(amenity.getCreatedAt())
                .updatedAt(amenity.getUpdatedAt())
                .build();
    }
}

package com.room_service.room.mapper;

import org.springframework.stereotype.Component;

import com.room_service.room.dto.amenity.RoomAmenityResponse;
import com.room_service.room.model.room_amenity.RoomAmenity;

@Component
public class RoomAmenityMapper {
    public RoomAmenityResponse toResponse(RoomAmenity relation) {
        return RoomAmenityResponse.builder()
                .amenityId(relation.getAmenity().getId())
                .amenityName(relation.getAmenity().getName())
                .icon(relation.getAmenity().getIcon())
                .amenityGroup(relation.getAmenity().getAmenityGroup())
                .description(relation.getAmenity().getDescription())
                .amenityDisplayOrder(relation.getAmenity().getDisplayOrder())
                .displayOrder(relation.getDisplayOrder())
                .createdAt(relation.getCreatedAt())
                .updatedAt(relation.getUpdatedAt())
                .build();
    }
}

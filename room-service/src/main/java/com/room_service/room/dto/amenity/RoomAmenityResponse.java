package com.room_service.room.dto.amenity;

import java.time.LocalDateTime;

import com.room_service.room.model.amenity.AmenityGroup;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomAmenityResponse {
    private Long amenityId;
    private String amenityName;
    private String icon;
    private AmenityGroup amenityGroup;
    private String description;
    private Integer amenityDisplayOrder; 
    private Integer displayOrder;       
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

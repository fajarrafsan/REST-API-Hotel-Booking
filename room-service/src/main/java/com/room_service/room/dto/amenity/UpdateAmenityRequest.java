package com.room_service.room.dto.amenity;

import com.room_service.room.model.amenity.AmenityGroup;
import com.room_service.room.model.amenity.AmenityStatus;

import jakarta.validation.constraints.Size;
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
public class UpdateAmenityRequest {
    @Size(max = 150)
    private String name;
    @Size(max = 100)
    private String icon;
    private AmenityGroup amenityGroup;
    private String description;
    private Integer displayOrder;
    private AmenityStatus status;
}
package com.room_service.room.dto.amenity;

import java.time.LocalDateTime;

import com.room_service.room.model.amenity.AmenityGroup;
import com.room_service.room.model.amenity.AmenityStatus;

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
public class AmenityResponse {
    private Long id;
    private String name;
    private String icon;
    private AmenityGroup amenityGroup;
    private String description;
    private Integer displayOrder;
    private AmenityStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

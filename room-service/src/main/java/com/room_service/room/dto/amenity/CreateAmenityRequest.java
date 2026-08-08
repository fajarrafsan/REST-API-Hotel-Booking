package com.room_service.room.dto.amenity;

import com.room_service.room.model.amenity.AmenityGroup;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
public class CreateAmenityRequest {
    @NotBlank(message = "Amenity name is required")
    @Size(max = 150)
    private String name;

    @Size(max = 100)
    private String icon;

    @NotNull(message = "Amenity group is required")
    private AmenityGroup amenityGroup;

    @Size(max = 500)
    private String description;

    @Min(value = 0, message = "Display order cannot be negative")
    private Integer displayOrder;
}
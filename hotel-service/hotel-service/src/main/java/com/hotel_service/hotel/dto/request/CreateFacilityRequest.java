package com.hotel_service.hotel.dto.request;

import com.hotel_service.hotel.models.FacilityCategory;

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
public class CreateFacilityRequest {
    @NotBlank(message = "Facility name is required")
    @Size(max = 100)
    private String name;

    @Size(max = 100)
    private String icon;

    @NotNull(message = "Category is required")
    private FacilityCategory category;

    @Size(max = 500)
    private String description;
}

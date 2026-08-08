package com.hotel_service.hotel.dto.request;

import com.hotel_service.hotel.models.FacilityCategory;
import com.hotel_service.hotel.models.FacilityStatus;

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
public class UpdateFacilityRequest {

    @Size(max = 100, message = "Facility name must not exceed 100 characters")
    private String name;

    @Size(max = 100, message = "Icon length must not exceed 100 characters")
    private String icon;

    private FacilityCategory category;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;

    private FacilityStatus status;
}

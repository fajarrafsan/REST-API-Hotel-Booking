package com.hotel_service.hotel.dto.response;

import java.time.LocalDateTime;

import com.hotel_service.hotel.models.FacilityCategory;
import com.hotel_service.hotel.models.FacilityStatus;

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
public class FacilityResponse {

    private Long id;
    private String name;
    private String icon;
    private FacilityCategory category;
    private String description;
    private FacilityStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

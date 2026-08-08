package com.hotel_service.hotel.mapper;

import org.springframework.stereotype.Component;

import com.hotel_service.hotel.dto.request.CreateFacilityRequest;
import com.hotel_service.hotel.dto.request.UpdateFacilityRequest;
import com.hotel_service.hotel.dto.response.FacilityResponse;
import com.hotel_service.hotel.models.Facility;
import com.hotel_service.hotel.models.FacilityStatus;

@Component
public class FacilityMapper {
    public Facility toEntity(CreateFacilityRequest request) {
        return Facility.builder()
                .name(request.getName())
                .icon(request.getIcon())
                .category(request.getCategory())
                .description(request.getDescription())
                .status(FacilityStatus.ACTIVE)
                .build();
    }

    public FacilityResponse toResponse(Facility facility) {
        return FacilityResponse.builder()
                .id(facility.getId())
                .name(facility.getName())
                .icon(facility.getIcon())
                .category(facility.getCategory())
                .description(facility.getDescription())
                .status(facility.getStatus())
                .createdAt(facility.getCreatedAt())
                .updatedAt(facility.getUpdatedAt())
                .build();
    }

    public void updateEntity(Facility facility, UpdateFacilityRequest request) {
        if (request == null || facility == null) {
            return;
        }

        if (request.getName() != null && !request.getName().isBlank()) {
            facility.setName(request.getName());
        }
        if (request.getIcon() != null) {
            facility.setIcon(request.getIcon());
        }
        if (request.getCategory() != null) {
            facility.setCategory(request.getCategory());
        }
        if (request.getDescription() != null) {
            facility.setDescription(request.getDescription());
        }
        if (request.getStatus() != null) {
            facility.setStatus(request.getStatus());
        }
    }
}

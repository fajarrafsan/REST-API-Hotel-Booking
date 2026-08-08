package com.hotel_service.hotel.dto.request;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;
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
public class AssignHotelFacilitiesRequest {

    @NotEmpty(message = "Facility IDs are required")
    private List<Long> facilityIds;
}
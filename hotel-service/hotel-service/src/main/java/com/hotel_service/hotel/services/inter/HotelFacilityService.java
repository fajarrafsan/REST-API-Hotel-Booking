package com.hotel_service.hotel.services.inter;

import java.util.List;

import com.hotel_service.hotel.dto.request.AssignHotelFacilitiesRequest;
import com.hotel_service.hotel.dto.response.FacilityResponse;

public interface HotelFacilityService {
    List<FacilityResponse> assignFacilities(Long hotelId, AssignHotelFacilitiesRequest request);

    List<FacilityResponse> getFacilitiesByHotelId(Long hotelId);

    void removeFacilityFromHotel(Long hotelId, Long facilityId);
}

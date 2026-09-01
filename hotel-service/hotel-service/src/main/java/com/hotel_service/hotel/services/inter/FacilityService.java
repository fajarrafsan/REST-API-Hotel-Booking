package com.hotel_service.hotel.services.inter;

import java.util.List;

import com.hotel_service.hotel.dto.request.CreateFacilityRequest;
import com.hotel_service.hotel.dto.request.UpdateFacilityRequest;
import com.hotel_service.hotel.dto.response.FacilityResponse;

public interface FacilityService {

    FacilityResponse create(CreateFacilityRequest request);

    List<FacilityResponse> getAll();

    /** Public catalog: ACTIVE facilities only. */
    List<FacilityResponse> getAllActive();

    FacilityResponse getById(Long id);

    FacilityResponse update(Long id, UpdateFacilityRequest request);

    void delete(Long id);
}

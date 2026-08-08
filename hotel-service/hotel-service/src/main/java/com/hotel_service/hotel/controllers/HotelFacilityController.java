package com.hotel_service.hotel.controllers;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.hotel_service.common.ApiResponse;
import com.hotel_service.common.ResponseFactory;
import com.hotel_service.hotel.dto.request.AssignHotelFacilitiesRequest;
import com.hotel_service.hotel.dto.response.FacilityResponse;
import com.hotel_service.hotel.services.inter.HotelFacilityService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/admin/hotels")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class HotelFacilityController {
    private final HotelFacilityService hotelFacilityService;

    @PostMapping("/{hotelId}/facilities")
    public ResponseEntity<ApiResponse<List<FacilityResponse>>> assignFacilities(
            @PathVariable Long hotelId,
            @Valid @RequestBody AssignHotelFacilitiesRequest request) {

        log.info("[HotelController] Received request to assign facilities to hotel ID: {}", hotelId);

        List<FacilityResponse> response = hotelFacilityService.assignFacilities(hotelId, request);

        log.info("[HotelController] Successfully assigned facilities to hotel ID: {}", hotelId);
        return ResponseFactory.created("Hotel facilities assigned successfully", response);
    }

    @DeleteMapping("/{hotelId}/facilities/{facilityId}")
    public ResponseEntity<Void> removeFacility(
            @PathVariable Long hotelId,
            @PathVariable Long facilityId) {

        log.info("[HotelController] Received request to remove facility ID: {} from hotel ID: {}", facilityId, hotelId);

        hotelFacilityService.removeFacilityFromHotel(hotelId, facilityId);

        log.info("[HotelController] Successfully removed facility ID: {} from hotel ID: {}", facilityId, hotelId);
        return ResponseFactory.noContent();
    }

    @GetMapping("/{hotelId}/facilities")
    public ResponseEntity<ApiResponse<List<FacilityResponse>>> getByHotelId(
            @PathVariable Long hotelId) {

        log.info("[HotelController] Received request to fetch facilities for hotel ID: {}", hotelId);

        List<FacilityResponse> response = hotelFacilityService.getFacilitiesByHotelId(hotelId);

        log.info("[HotelController] Successfully retrieved {} facilities for hotel ID: {}", response.size(), hotelId);
        return ResponseFactory.ok("Hotel facilities retrieved successfully", response);
    }
}

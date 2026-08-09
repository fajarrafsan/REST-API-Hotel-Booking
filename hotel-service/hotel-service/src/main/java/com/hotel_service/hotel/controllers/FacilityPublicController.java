package com.hotel_service.hotel.controllers;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.hotel_service.common.ApiResponse;
import com.hotel_service.common.ResponseFactory;
import com.hotel_service.hotel.dto.response.FacilityResponse;
import com.hotel_service.hotel.services.inter.FacilityService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/facilities")
@RequiredArgsConstructor
public class FacilityPublicController {

    private final FacilityService facilityService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<FacilityResponse>>> getAllActive() {
        log.info("[FacilityPublicController] Public catalog request");
        List<FacilityResponse> response = facilityService.getAllActive();
        return ResponseFactory.ok("Facilities retrieved successfully", response);
    }
}

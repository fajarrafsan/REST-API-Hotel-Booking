package com.hotel_service.hotel.controllers;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.hotel_service.common.ApiResponse;
import com.hotel_service.common.ResponseFactory;
import com.hotel_service.hotel.dto.request.CreateFacilityRequest;
import com.hotel_service.hotel.dto.request.UpdateFacilityRequest;
import com.hotel_service.hotel.dto.response.FacilityResponse;
import com.hotel_service.hotel.services.inter.FacilityService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/admin/facilities")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class FacilityController {
    private final FacilityService facilityService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<FacilityResponse>>> getAll() {
        log.info("[FacilityController] Received request to fetch all facilities");

        List<FacilityResponse> response = facilityService.getAll();

        log.info("[FacilityController] Successfully retrieved {} facility/facilities", response.size());
        return ResponseFactory.ok("Facilities retrieved successfully", response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<FacilityResponse>> getById(@PathVariable Long id) {
        log.info("[FacilityController] Received request to fetch facility with ID: {}", id);

        FacilityResponse response = facilityService.getById(id);

        log.info("[FacilityController] Successfully retrieved facility with ID: {}", id);
        return ResponseFactory.ok("Facility retrieved successfully", response);
    }

    @PostMapping
    public ResponseEntity<ApiResponse<FacilityResponse>> create(
            @Valid @RequestBody CreateFacilityRequest request) {

        log.info("[FacilityController] Received request to create facility: {}", request.getName());

        FacilityResponse response = facilityService.create(request);

        log.info("[FacilityController] Returning success response for facility creation: {}", request.getName());

        return ResponseFactory.created("Facility created successfully", response);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ApiResponse<FacilityResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateFacilityRequest request) {

        log.info("[FacilityController] Received request to update facility ID: {}", id);

        FacilityResponse response = facilityService.update(id, request);

        log.info("[FacilityController] Successfully updated facility ID: {}", id);
        return ResponseFactory.ok("Facility updated successfully", response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        log.info("[FacilityController] Received request to delete facility ID: {}", id);

        facilityService.delete(id);

        log.info("[FacilityController] Successfully deleted facility ID: {}", id);
        return ResponseFactory.noContent();
    }
}

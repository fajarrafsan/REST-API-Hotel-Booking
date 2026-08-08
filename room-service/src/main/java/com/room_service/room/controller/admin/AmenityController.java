package com.room_service.room.controller.admin;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.room_service.common.ApiResponse;
import com.room_service.common.ResponseFactory;
import com.room_service.room.dto.amenity.AmenityResponse;
import com.room_service.room.dto.amenity.CreateAmenityRequest;
import com.room_service.room.dto.amenity.UpdateAmenityRequest;
import com.room_service.room.service.amenity.AmenityService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@RestController
@RequestMapping("/api/admin/amenities")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AmenityController {

    private final AmenityService amenityService;

    @PostMapping
    public ResponseEntity<ApiResponse<AmenityResponse>> create(@Valid @RequestBody CreateAmenityRequest request) {
        log.info("[AmenityController] REST request to create amenity, request payload: {}", request);

        AmenityResponse response = amenityService.create(request);

        log.info("[AmenityController] Successfully created amenity with ID: {}", response.getId());
        return ResponseFactory.created("Amenity created successfully", response);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ApiResponse<AmenityResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateAmenityRequest request) {
        log.info("[AmenityController] REST request to update amenity with ID: {}, request payload: {}", id, request);

        AmenityResponse response = amenityService.update(id, request);

        log.info("[AmenityController] Successfully updated amenity with ID: {}", id);
        return ResponseFactory.ok("Amenity updated successfully", response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        log.info("[AmenityController] REST request to delete amenity with ID: {}", id);

        amenityService.delete(id);

        log.info("[AmenityController] Successfully deleted amenity with ID: {}", id);
        return ResponseFactory.noContent();
    }
}

package com.room_service.room.controller.all;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.room_service.common.ApiResponse;
import com.room_service.common.ResponseFactory;
import com.room_service.room.dto.amenity.AmenityGroupResponse;
import com.room_service.room.dto.amenity.AmenityResponse;
import com.room_service.room.service.amenity.AmenityService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/amenities")
@RequiredArgsConstructor
public class AmenityPublicController {

    private final AmenityService amenityService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<AmenityResponse>>> getAll() {
        log.info("[AmenityController] REST request to fetch all amenities");

        List<AmenityResponse> response = amenityService.getAll();

        log.info("[AmenityController] Successfully retrieved {} amenities", response.size());
        return ResponseFactory.ok("Amenities retrieved successfully", response);
    }

    @GetMapping("/top")
    public ResponseEntity<ApiResponse<List<AmenityResponse>>> getTop() {
        log.info("[AmenityController] REST request to fetch top amenities");

        List<AmenityResponse> response = amenityService.getTop();

        log.info("[AmenityController] Successfully retrieved {} top amenities", response.size());
        return ResponseFactory.ok("Top amenities retrieved successfully", response);
    }

    @GetMapping("/grouped")
    public ResponseEntity<ApiResponse<List<AmenityGroupResponse>>> getGrouped() {
        log.info("[AmenityController] REST request to fetch grouped amenities");

        List<AmenityGroupResponse> response = amenityService.getGrouped();

        log.info("[AmenityController] Successfully retrieved {} amenity groups", response.size());
        return ResponseFactory.ok("Amenities grouped successfully", response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AmenityResponse>> getById(@PathVariable Long id) {
        log.info("[AmenityController] REST request to fetch amenity with ID: {}", id);

        AmenityResponse response = amenityService.getById(id);

        log.info("[AmenityController] Successfully retrieved amenity with ID: {}", id);
        return ResponseFactory.ok("Amenity retrieved successfully", response);
    }
}

package com.hotel_service.hotel.controllers;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.hotel_service.common.ApiResponse;
import com.hotel_service.common.MessageConstants;
import com.hotel_service.common.ResponseFactory;
import com.hotel_service.hotel.dto.request.CreateHotelRequest;
import com.hotel_service.hotel.dto.request.UpdateHotelRequest;
import com.hotel_service.hotel.dto.response.HotelResponse;
import com.hotel_service.hotel.models.HotelStatus;
import com.hotel_service.hotel.models.PropertyType;
import com.hotel_service.hotel.services.inter.HotelService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/admin/hotels")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class HotelController {

    private final HotelService hotelService;

    @PostMapping
    public ResponseEntity<ApiResponse<HotelResponse>> createHotel(
            @Valid @RequestBody CreateHotelRequest request) {

        log.info("[HotelController] Creating a new hotel: '{}'", request.getName());

        HotelResponse response = hotelService.createHotel(request);

        log.info("[HotelController] Hotel created successfully with ID: {}", response.getId());
        return ResponseFactory.created(MessageConstants.HOTEL_CREATED, response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<HotelResponse>> updateHotel(
            @PathVariable Long id,
            @Valid @RequestBody UpdateHotelRequest request) {

        log.info("[HotelController] Updating hotel with ID: {}", id);

        HotelResponse response = hotelService.updateHotel(id, request);

        log.info("[HotelController] Hotel ID: {} updated successfully", id);
        return ResponseFactory.ok(MessageConstants.HOTEL_UPDATED, response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<HotelResponse>> getHotelById(@PathVariable Long id) {
        log.debug("[HotelController] Fetching details for hotel ID: {}", id);

        HotelResponse response = hotelService.getHotelById(id);
        return ResponseFactory.ok(MessageConstants.HOTEL_FOUND, response);
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedModel<HotelResponse>>> getAllHotels(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) HotelStatus status,
            @RequestParam(required = false) PropertyType propertyType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        log.debug(
                "[HotelController] Fetching hotels. Filters -> keyword: '{}', city: '{}', status: '{}', propertyType: '{}'. Pagination -> page: {}, size: {}, sortBy: {}, direction: {}",
                keyword, city, status, propertyType, page, size, sortBy, direction);

        Sort sort = direction.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<HotelResponse> response = hotelService.getAllHotels(
                keyword, city, status, propertyType, pageable);

        PagedModel<HotelResponse> pagedModel = new PagedModel<>(response);

        log.debug("[HotelController] Hotels fetched. Current page elements: {}, Total elements: {}, Total pages: {}",
                response.getNumberOfElements(), response.getTotalElements(), response.getTotalPages());

        return ResponseFactory.ok(MessageConstants.HOTELS_FOUND, pagedModel);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteHotel(@PathVariable Long id) {
        log.info("[HotelController] Received request to delete hotel ID: {}", id);

        hotelService.deleteHotel(id);

        log.info("[HotelController] Successfully deleted hotel ID: {}", id);
        return ResponseFactory.noContent();
    }
}

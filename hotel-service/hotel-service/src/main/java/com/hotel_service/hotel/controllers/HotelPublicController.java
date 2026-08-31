package com.hotel_service.hotel.controllers;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.hotel_service.common.ApiResponse;
import com.hotel_service.common.MessageConstants;
import com.hotel_service.common.ResponseFactory;
import com.hotel_service.hotel.dto.response.FacilityResponse;
import com.hotel_service.hotel.dto.response.HotelImageResponse;
import com.hotel_service.hotel.dto.response.HotelResponse;
import com.hotel_service.hotel.models.HotelStatus;
import com.hotel_service.hotel.models.PropertyType;
import com.hotel_service.hotel.services.inter.HotelFacilityService;
import com.hotel_service.hotel.services.inter.HotelImageService;
import com.hotel_service.hotel.services.inter.HotelService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/hotels")
@RequiredArgsConstructor
public class HotelPublicController {

    private final HotelService hotelService;
    private final HotelFacilityService hotelFacilityService;
    private final HotelImageService hotelImageService;

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<HotelResponse>> getHotelById(@PathVariable Long id) {
        log.info("[HotelPublicController] Public detail request for hotel ID: {}", id);
        HotelResponse response = hotelService.getActiveHotelById(id);
        return ResponseFactory.ok(MessageConstants.HOTEL_FOUND, response);
    }

    @GetMapping("/{hotelId}/facilities")
    public ResponseEntity<ApiResponse<List<FacilityResponse>>> getHotelFacilities(@PathVariable Long hotelId) {
        log.info("[HotelPublicController] Public facilities request for hotel ID: {}", hotelId);
        hotelService.getActiveHotelById(hotelId);
        List<FacilityResponse> response = hotelFacilityService.getFacilitiesByHotelId(hotelId);
        return ResponseFactory.ok("Hotel facilities retrieved successfully", response);
    }

    @GetMapping("/{hotelId}/images")
    public ResponseEntity<ApiResponse<List<HotelImageResponse>>> getHotelImages(@PathVariable Long hotelId) {
        log.info("[HotelPublicController] Public images request for hotel ID: {}", hotelId);
        hotelService.getActiveHotelById(hotelId);
        List<HotelImageResponse> response = hotelImageService.getImagesByHotelId(hotelId);
        return ResponseFactory.ok("Hotel images retrieved successfully", response);
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedModel<HotelResponse>>> searchHotels(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) PropertyType propertyType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        log.info("[HotelPublicController] Search request. Keyword: '{}', City: '{}', PropertyType: '{}', Page: {}, Size: {}",
                keyword, city, propertyType, page, size);

        Sort sort = direction.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<HotelResponse> response = hotelService.getAllHotels(
                keyword, city, HotelStatus.ACTIVE, propertyType, pageable);

        PagedModel<HotelResponse> pagedModel = new PagedModel<>(response);

        return ResponseFactory.ok("Hotels retrieved successfully", pagedModel);
    }
}

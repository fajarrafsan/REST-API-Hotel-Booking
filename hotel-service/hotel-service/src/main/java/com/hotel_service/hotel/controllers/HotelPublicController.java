package com.hotel_service.hotel.controllers;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.hotel_service.common.ApiResponse;
import com.hotel_service.common.ResponseFactory;
import com.hotel_service.hotel.dto.response.HotelResponse;
import com.hotel_service.hotel.models.HotelStatus;
import com.hotel_service.hotel.services.inter.HotelService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/hotels")
@RequiredArgsConstructor
public class HotelPublicController {

    private final HotelService hotelService;

    @GetMapping
    public ResponseEntity<ApiResponse<PagedModel<HotelResponse>>> searchHotels(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String city,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        log.info("[HotelPublicController] Search request. Keyword: '{}', City: '{}', Page: {}, Size: {}", 
                keyword, city, page, size);

        Sort sort = direction.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<HotelResponse> response = hotelService.getAllHotels(keyword, city, HotelStatus.ACTIVE, pageable);

        PagedModel<HotelResponse> pagedModel = new PagedModel<>(response);

        return ResponseFactory.ok("Hotels retrieved successfully", pagedModel);
    }
}

package com.hotel_service.hotel.controllers;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.hotel_service.hotel.dto.response.HotelResponse;
import com.hotel_service.hotel.dto.response.HotelSummaryResponse;
import com.hotel_service.hotel.services.inter.HotelService;

import lombok.RequiredArgsConstructor;

/**
 * Internal hotel lookups go through {@link HotelService} so they reuse the same
 * Redis cache as the public get-by-id path.
 */
@RestController
@RequestMapping("/api/internal/hotels")
@RequiredArgsConstructor
public class HotelInternalController {

    private final HotelService hotelService;

    @GetMapping("/{id}")
    public HotelSummaryResponse getHotelById(@PathVariable Long id) {
        HotelResponse hotel = hotelService.getHotelById(id);
        return new HotelSummaryResponse(hotel.getId(), hotel.getName(), hotel.getCheckInTime());
    }
}

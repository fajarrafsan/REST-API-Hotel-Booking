package com.room_service.room.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "hotel-service", path = "/api/internal/hotels")
public interface HotelClient {
    @GetMapping("/{id}")
    HotelSummaryResponse getHotelById(@PathVariable("id") Long id);
}

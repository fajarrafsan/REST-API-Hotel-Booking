package com.roomly.invoice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.roomly.invoice.client.dto.HotelSummaryResponse;

@FeignClient(name = "hotel-service", path = "/api/internal/hotels")
public interface HotelInternalClient {

    @GetMapping("/{hotelId}")
    HotelSummaryResponse getHotelById(@PathVariable("hotelId") Long hotelId);
}

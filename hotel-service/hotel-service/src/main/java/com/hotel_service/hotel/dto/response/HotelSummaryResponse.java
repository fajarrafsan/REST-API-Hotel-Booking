package com.hotel_service.hotel.dto.response;

import java.time.LocalTime;

public record HotelSummaryResponse(Long id, String name, LocalTime checkInTime) {

}

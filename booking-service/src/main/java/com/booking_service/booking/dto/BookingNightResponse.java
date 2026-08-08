package com.booking_service.booking.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingNightResponse {
    private Long id;
    private LocalDate stayDate;
    private Long roomPriceId;
    private Long roomAvailabilityId;
    private BigDecimal pricePerNight;
    private String availabilityStatusSnapshot;
    private LocalDateTime createdAt;
}
package com.booking_service.client.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Min;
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
public class ReleaseAvailabilityRequest {
    private LocalDate checkInDate;
    private LocalDate checkOutDate;
    @Min(1)
    private Integer quantity;
    private String bookingCode;
}

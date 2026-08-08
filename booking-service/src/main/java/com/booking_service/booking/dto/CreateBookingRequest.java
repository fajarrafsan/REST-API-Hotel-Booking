package com.booking_service.booking.dto;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
public class CreateBookingRequest {

    @NotNull(message = "User id is required")
    private Long userId;

    @NotNull(message = "Room id is required")
    private Long roomId;

    @NotNull(message = "Check in date is required")
    private LocalDate checkInDate;

    @NotNull(message = "Check out date is required")
    private LocalDate checkOutDate;

    @NotNull(message = "Adult count is required")
    @Min(value = 1, message = "Adult count must be at least 1")
    private Integer adultCount;

    @NotNull(message = "Child count is required")
    @Min(value = 0, message = "Child count cannot be negative")
    private Integer childCount;

    @NotEmpty(message = "At least one guest is required")
    private List<@Valid CreateBookingGuestRequest> guests;

    @Size(max = 1000)
    private String specialRequest;
}
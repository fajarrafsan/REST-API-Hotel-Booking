package com.booking_service.booking.dto;

import jakarta.validation.constraints.NotBlank;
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
public class CreateBookingGuestRequest {

    @NotBlank(message = "Guest name is required")
    @Size(max = 150)
    private String fullName;

    @Size(max = 150)
    private String email;

    @Size(max = 30)
    private String phone;

    private Boolean isPrimaryGuest;
}
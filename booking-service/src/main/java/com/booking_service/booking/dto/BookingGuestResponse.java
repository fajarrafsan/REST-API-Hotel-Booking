package com.booking_service.booking.dto;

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
public class BookingGuestResponse {
    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private Boolean isPrimaryGuest;
    private LocalDateTime createdAt;
}
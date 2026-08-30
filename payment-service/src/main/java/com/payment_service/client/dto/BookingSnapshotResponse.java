package com.payment_service.client.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Subset of booking-service BookingResponse used to authorize and hydrate payments.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class BookingSnapshotResponse {

    private Long id;
    private String bookingCode;

    private Long userId;
    private Long hotelId;
    private Long roomId;

    private String currency;
    private BigDecimal totalAmount;

    private String status;
    private String paymentStatus;
    private LocalDateTime holdExpiresAt;
}

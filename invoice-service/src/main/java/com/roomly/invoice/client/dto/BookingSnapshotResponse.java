package com.roomly.invoice.client.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Mirrors only the parts of booking-service's response that end up on the
 * invoice; unknown fields are ignored so booking-service can keep evolving its
 * payload without breaking invoice generation.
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

    private String roomName;
    private String hotelName;

    private LocalDate checkInDate;
    private LocalDate checkOutDate;
    private Integer nightsCount;

    private String currency;
    private BigDecimal subtotalAmount;
    private BigDecimal taxAmount;
    private BigDecimal serviceFeeAmount;
    private BigDecimal discountAmount;
    private BigDecimal totalAmount;

    private String status;
    private String paymentStatus;

    private List<BookingGuestSnapshot> guests;
    private List<BookingNightSnapshot> nights;

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class BookingGuestSnapshot {
        private String fullName;
        private String email;
        private Boolean isPrimaryGuest;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class BookingNightSnapshot {
        private LocalDate stayDate;
        private BigDecimal pricePerNight;
    }
}

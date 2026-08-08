package com.booking_service.booking.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.booking_service.booking.model.BookingStatus;
import com.booking_service.booking.model.PaymentStatus;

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
public class BookingResponse {
    private Long id;
    private String bookingCode;

    private Long userId;
    private Long hotelId;
    private Long roomId;
    private Long assignedRoomUnitId;

    private String roomName;
    private String hotelName;

    private LocalDate checkInDate;
    private LocalDate checkOutDate;
    private Integer adultCount;
    private Integer childCount;
    private Integer nightsCount;

    private String currency;
    private BigDecimal subtotalAmount;
    private BigDecimal taxAmount;
    private BigDecimal serviceFeeAmount;
    private BigDecimal discountAmount;
    private BigDecimal totalAmount;

    private String specialRequest;

    private BookingStatus status;
    private PaymentStatus paymentStatus;

    private LocalDateTime holdExpiresAt;
    private LocalDateTime confirmedAt;
    private LocalDateTime cancelledAt;
    private LocalDateTime checkedInAt;
    private LocalDateTime checkedOutAt;

    private List<BookingGuestResponse> guests;
    private List<BookingNightResponse> nights;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

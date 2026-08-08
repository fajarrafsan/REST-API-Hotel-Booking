package com.booking_service.booking.dto.request;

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
public class SyncBookingPaymentRequest {
    private String paymentStatus;
    private String bookingStatus;
    private Long paymentId;
    private String paymentCode;
    private String orderId;
    private String paymentMethod;
    private String failureReason;
    private LocalDateTime paidAt;
    private LocalDateTime expiredAt;
    private LocalDateTime cancelledAt;
}

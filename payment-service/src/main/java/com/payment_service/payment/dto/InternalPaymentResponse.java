package com.payment_service.payment.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.payment_service.payment.models.PaymentStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Trimmed payment view for service-to-service reads. Gateway tokens, redirect
 * URLs and raw provider payloads are intentionally left out.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InternalPaymentResponse {

    private Long id;
    private String paymentCode;
    private Long bookingId;
    private String bookingCode;
    private Long userId;
    private Long hotelId;
    private Long roomId;
    private String paymentMethod;
    private BigDecimal amount;
    private String currency;
    private PaymentStatus status;
    private LocalDateTime paidAt;
}

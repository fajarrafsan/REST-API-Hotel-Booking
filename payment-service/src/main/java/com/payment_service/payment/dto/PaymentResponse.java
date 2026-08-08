package com.payment_service.payment.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.payment_service.payment.models.GatewayType;
import com.payment_service.payment.models.PaymentStatus;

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
public class PaymentResponse {
    private Long id;
    private String paymentCode;
    private Long bookingId;
    private String bookingCode;
    private Long userId;
    private Long hotelId;
    private Long roomId;
    private GatewayType gateway;
    private String paymentMethod;
    private BigDecimal amount;
    private String currency;
    private PaymentStatus status;
    private String transactionId;
    private String orderId;
    private String snapToken;
    private String redirectUrl;
    private LocalDateTime paidAt;
    private LocalDateTime expiredAt;
    private LocalDateTime cancelledAt;
    private LocalDateTime refundedAt;
    private String failureReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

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
public class CreatePaymentResponse {
    private Long paymentId;
    private String paymentCode;
    private String orderId;
    private GatewayType gateway;
    private String snapToken;
    private String redirectUrl;
    private PaymentStatus status;
    private BigDecimal amount;
    private String currency;
    private LocalDateTime createdAt;
}
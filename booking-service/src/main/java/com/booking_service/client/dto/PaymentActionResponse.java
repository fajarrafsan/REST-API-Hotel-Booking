package com.booking_service.client.dto;

import java.math.BigDecimal;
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
public class PaymentActionResponse {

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
    private String status;
    private String transactionId;
    private String orderId;
    private LocalDateTime paidAt;
    private LocalDateTime cancelledAt;
    private String failureReason;
}

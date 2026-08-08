package com.roomly.invoice.client.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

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
@JsonIgnoreProperties(ignoreUnknown = true)
public class PaymentSnapshotResponse {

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
    private LocalDateTime paidAt;
}

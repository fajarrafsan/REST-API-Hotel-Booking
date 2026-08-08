package com.roomly.invoice.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.roomly.invoice.model.InvoiceStatus;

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
public class InvoiceResponse {

    private Long id;
    private String invoiceNumber;

    private Long bookingId;
    private String bookingCode;
    private Long paymentId;
    private String paymentCode;

    private Long userId;
    private Long hotelId;
    private Long roomId;

    private String customerName;
    private String customerEmail;
    private String hotelName;
    private String roomName;

    private LocalDate invoiceDate;
    private LocalDate checkInDate;
    private LocalDate checkOutDate;
    private Integer nightsCount;

    private BigDecimal subtotalAmount;
    private BigDecimal taxAmount;
    private BigDecimal serviceFeeAmount;
    private BigDecimal discountAmount;
    private BigDecimal totalAmount;
    private String currency;

    private String paymentMethod;
    private LocalDateTime paidAt;

    private InvoiceStatus status;
    private LocalDateTime issuedAt;
    private LocalDateTime voidedAt;
    private String voidReason;
    private LocalDateTime refundedAt;

    private List<InvoiceItemResponse> items;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

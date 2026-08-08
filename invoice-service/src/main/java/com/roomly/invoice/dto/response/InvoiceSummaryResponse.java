package com.roomly.invoice.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.roomly.invoice.model.InvoiceStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Line items are deliberately omitted so list endpoints stay cheap.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceSummaryResponse {

    private Long id;
    private String invoiceNumber;
    private Long bookingId;
    private String bookingCode;
    private Long userId;
    private Long hotelId;
    private String hotelName;
    private String customerName;
    private LocalDate invoiceDate;
    private LocalDate checkInDate;
    private LocalDate checkOutDate;
    private BigDecimal totalAmount;
    private String currency;
    private InvoiceStatus status;
    private LocalDateTime issuedAt;
    private LocalDateTime createdAt;
}

package com.booking_service.booking.cancellation.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.booking_service.booking.cancellation.model.RefundGateway;
import com.booking_service.booking.cancellation.model.RefundStatus;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingRefundResponse {
    private Long id;
    private Long cancellationId;
    private Long bookingId;
    private Long paymentId;
    private String refundCode;
    private RefundGateway gateway;
    private BigDecimal refundAmount;
    private String refundReason;
    private String gatewayRefundId;
    private String gatewayOrderId;
    private RefundStatus status;
    private LocalDateTime requestedAt;
    private LocalDateTime processedAt;
    private LocalDateTime failedAt;
    private String failureReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
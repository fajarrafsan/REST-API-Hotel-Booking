package com.booking_service.booking.cancellation.dto.request;

import java.math.BigDecimal;

import com.booking_service.booking.cancellation.model.RefundGateway;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateBookingRefundRequest {

    @NotNull(message = "paymentId is required")
    private Long paymentId;

    @NotNull(message = "refundAmount is required")
    private BigDecimal refundAmount;

    @Size(max = 500)
    private String refundReason;

    @NotNull(message = "gateway is required")
    private RefundGateway gateway;

    @Size(max = 100)
    private String gatewayOrderId;
}
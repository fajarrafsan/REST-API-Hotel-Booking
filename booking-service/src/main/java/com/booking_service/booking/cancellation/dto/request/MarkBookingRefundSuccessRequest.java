package com.booking_service.booking.cancellation.dto.request;

import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MarkBookingRefundSuccessRequest {

    @Size(max = 100)
    private String gatewayRefundId;

    @Size(max = 100)
    private String gatewayOrderId;

    @Size(max = 10000)
    private String rawResponse;
}
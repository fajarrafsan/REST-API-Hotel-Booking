package com.booking_service.booking.cancellation.dto.request;

import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MarkBookingRefundFailedRequest {

    @Size(max = 500)
    private String failureReason;

    @Size(max = 10000)
    private String rawResponse;
}
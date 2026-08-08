package com.booking_service.booking.cancellation.policy;

import java.math.BigDecimal;

import com.booking_service.booking.cancellation.model.RefundStatus;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CancellationPolicyEvaluation {

    private final boolean refundable;
    private final BigDecimal cancellationFeeAmount;
    private final BigDecimal refundAmount;
    private final RefundStatus refundStatus;
}

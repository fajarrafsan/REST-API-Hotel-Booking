package com.booking_service.booking.cancellation.policy;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Frozen copy of the room REFUND policy at booking-create time.
 * Cancel calculations use this snapshot, never the live room policy.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CancellationPolicySnapshot {

    private Long roomId;
    private Long policyId;
    private String title;
    private String description;
    private boolean refundable;
    private int freeCancelDays;
    private String feeType;
    private BigDecimal feeValue;
    private LocalDateTime capturedAt;
}

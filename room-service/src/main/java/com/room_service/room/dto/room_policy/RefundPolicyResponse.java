package com.room_service.room.dto.room_policy;

import java.math.BigDecimal;

import com.room_service.room.model.room_policy.RefundFeeType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Compact REFUND policy view for booking-service to snapshot at create time.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefundPolicyResponse {

    private Long roomId;
    private Long policyId;
    private String title;
    private String description;
    private Boolean isRefundable;
    private Integer freeCancelDays;
    private RefundFeeType feeType;
    private BigDecimal feeValue;
}
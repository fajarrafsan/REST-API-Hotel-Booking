package com.room_service.room.dto.room_policy;

import java.math.BigDecimal;

import com.room_service.room.model.room_policy.RefundFeeType;
import com.room_service.room.model.room_policy.RoomPolicyType;

import jakarta.validation.constraints.NotNull;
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
public class CreateRoomPolicyRequest {

    @NotNull(message = "Policy type is required")
    private RoomPolicyType policyType;

    private String title;

    private String description;

    private Integer displayOrder;

    private Boolean isRefundable;

    private Integer freeCancelDays;

    private RefundFeeType feeType;

    private BigDecimal feeValue;
}
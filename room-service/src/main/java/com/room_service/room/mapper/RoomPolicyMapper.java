package com.room_service.room.mapper;

import org.springframework.stereotype.Component;

import com.room_service.room.dto.room_policy.CreateRoomPolicyRequest;
import com.room_service.room.dto.room_policy.RefundPolicyResponse;
import com.room_service.room.dto.room_policy.RoomPolicyResponse;
import com.room_service.room.dto.room_policy.UpdateRoomPolicyRequest;
import com.room_service.room.model.room.Room;
import com.room_service.room.model.room_policy.RoomPolicy;
import com.room_service.room.model.room_policy.RoomPolicyStatus;

@Component
public class RoomPolicyMapper {

    public RoomPolicy toEntity(Room room, CreateRoomPolicyRequest request) {
        return RoomPolicy.builder()
                .room(room)
                .policyType(request.getPolicyType())
                .title(request.getTitle())
                .description(request.getDescription())
                .displayOrder(request.getDisplayOrder())
                .isRefundable(request.getIsRefundable())
                .freeCancelDays(request.getFreeCancelDays())
                .feeType(request.getFeeType())
                .feeValue(request.getFeeValue())
                .status(RoomPolicyStatus.ACTIVE)
                .build();
    }

    public void updateEntityFromRequest(UpdateRoomPolicyRequest request, RoomPolicy policy) {
        if (request.getPolicyType() != null) {
            policy.setPolicyType(request.getPolicyType());
        }
        if (request.getTitle() != null) {
            policy.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            policy.setDescription(request.getDescription());
        }
        if (request.getDisplayOrder() != null) {
            policy.setDisplayOrder(request.getDisplayOrder());
        }
        if (request.getIsRefundable() != null) {
            policy.setIsRefundable(request.getIsRefundable());
        }
        if (request.getFreeCancelDays() != null) {
            policy.setFreeCancelDays(request.getFreeCancelDays());
        }
        if (request.getFeeType() != null) {
            policy.setFeeType(request.getFeeType());
        }
        if (request.getFeeValue() != null) {
            policy.setFeeValue(request.getFeeValue());
        }
        if (request.getStatus() != null) {
            policy.setStatus(request.getStatus());
        }
    }

    public RoomPolicyResponse toResponse(RoomPolicy policy) {
        return RoomPolicyResponse.builder()
                .id(policy.getId())
                .roomId(policy.getRoom().getId())
                .roomName(policy.getRoom().getRoomName())
                .policyType(policy.getPolicyType())
                .title(policy.getTitle())
                .description(policy.getDescription())
                .displayOrder(policy.getDisplayOrder())
                .isRefundable(policy.getIsRefundable())
                .freeCancelDays(policy.getFreeCancelDays())
                .feeType(policy.getFeeType())
                .feeValue(policy.getFeeValue())
                .status(policy.getStatus())
                .createdAt(policy.getCreatedAt())
                .updatedAt(policy.getUpdatedAt())
                .build();
    }

    public RefundPolicyResponse toRefundResponse(RoomPolicy policy) {
        return RefundPolicyResponse.builder()
                .roomId(policy.getRoom().getId())
                .policyId(policy.getId())
                .title(policy.getTitle())
                .description(policy.getDescription())
                .isRefundable(policy.getIsRefundable())
                .freeCancelDays(policy.getFreeCancelDays())
                .feeType(policy.getFeeType())
                .feeValue(policy.getFeeValue())
                .build();
    }
}
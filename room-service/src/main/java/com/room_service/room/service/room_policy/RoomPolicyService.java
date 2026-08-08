package com.room_service.room.service.room_policy;

import java.util.List;

import com.room_service.room.dto.room_policy.CreateRoomPolicyRequest;
import com.room_service.room.dto.room_policy.RefundPolicyResponse;
import com.room_service.room.dto.room_policy.RoomPolicyGroupResponse;
import com.room_service.room.dto.room_policy.RoomPolicyResponse;
import com.room_service.room.dto.room_policy.UpdateRoomPolicyRequest;

public interface RoomPolicyService {

    /**
     * Create a new policy for a room
     * 
     * @param roomId the room ID
     * @param request the create request
     * @return the created policy response
     */
    RoomPolicyResponse create(Long roomId, CreateRoomPolicyRequest request);

    /**
     * Get all active policies for a room
     * 
     * @param roomId the room ID
     * @return list of policy responses
     */
    List<RoomPolicyResponse> getByRoomId(Long roomId);

    /**
     * Get all active policies for a room grouped by policy type
     * 
     * @param roomId the room ID
     * @return list of grouped policy responses
     */
    List<RoomPolicyGroupResponse> getGroupedByRoomId(Long roomId);

    /**
     * Update a policy
     * 
     * @param policyId the policy ID
     * @param request the update request
     * @return the updated policy response
     */
    RoomPolicyResponse update(Long policyId, UpdateRoomPolicyRequest request);

    /**
     * Soft delete a policy (set status to INACTIVE)
     * 
     * @param policyId the policy ID
     */
    void delete(Long policyId);

    /**
     * Active REFUND policy for a room, used by booking-service to snapshot
     * cancellation rules at booking create time.
     */
    RefundPolicyResponse getRefundPolicy(Long roomId);
}
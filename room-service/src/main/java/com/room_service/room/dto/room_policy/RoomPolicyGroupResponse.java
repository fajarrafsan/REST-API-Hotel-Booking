package com.room_service.room.dto.room_policy;

import java.util.List;

import com.room_service.room.model.room_policy.RoomPolicyType;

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
public class RoomPolicyGroupResponse {

    private RoomPolicyType policyType;
    private List<RoomPolicyResponse> items;
}
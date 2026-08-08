package com.room_service.room.controller.all;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.room_service.common.ApiResponse;
import com.room_service.common.ResponseFactory;
import com.room_service.room.dto.room_policy.RoomPolicyGroupResponse;
import com.room_service.room.dto.room_policy.RoomPolicyResponse;
import com.room_service.room.service.room_policy.RoomPolicyService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomPolicyPublicController {

    private final RoomPolicyService roomPolicyService;

    @GetMapping("/{roomId}/policies")
    public ResponseEntity<ApiResponse<List<RoomPolicyResponse>>> getByRoomId(@PathVariable Long roomId) {

        log.info("[RoomPolicyPublicController] REST request to get policies for roomId: {}", roomId);

        List<RoomPolicyResponse> response = roomPolicyService.getByRoomId(roomId);

        log.info("[RoomPolicyPublicController] Retrieved {} policies for roomId: {}", response.size(), roomId);

        return ResponseFactory.ok("Room policies retrieved successfully", response);
    }

    @GetMapping("/{roomId}/policies/grouped")
    public ResponseEntity<ApiResponse<List<RoomPolicyGroupResponse>>> getGroupedByRoomId(
            @PathVariable Long roomId) {

        log.info("[RoomPolicyPublicController] REST request to get grouped policies for roomId: {}", roomId);

        List<RoomPolicyGroupResponse> response = roomPolicyService.getGroupedByRoomId(roomId);

        log.info("[RoomPolicyPublicController] Retrieved {} groups for roomId: {}", response.size(), roomId);

        return ResponseFactory.ok("Room policies grouped successfully", response);
    }
}
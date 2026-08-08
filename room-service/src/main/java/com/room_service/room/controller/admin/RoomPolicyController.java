package com.room_service.room.controller.admin;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.room_service.common.ApiResponse;
import com.room_service.common.ResponseFactory;
import com.room_service.room.dto.room_policy.CreateRoomPolicyRequest;
import com.room_service.room.dto.room_policy.RoomPolicyResponse;
import com.room_service.room.dto.room_policy.UpdateRoomPolicyRequest;
import com.room_service.room.service.room_policy.RoomPolicyService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/admin/rooms")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class RoomPolicyController {

    private final RoomPolicyService roomPolicyService;

    @PostMapping("/{roomId}/policies")
    public ResponseEntity<ApiResponse<RoomPolicyResponse>> create(
            @PathVariable Long roomId,
            @Valid @RequestBody CreateRoomPolicyRequest request) {

        log.info("[RoomPolicyController] REST request to create policy for roomId: {}", roomId);

        RoomPolicyResponse response = roomPolicyService.create(roomId, request);

        log.info("[RoomPolicyController] Created policy ID: {} for roomId: {}", response.getId(), roomId);

        return ResponseFactory.created("Room policy created successfully", response);
    }

    @PatchMapping("/policies/{policyId}")
    public ResponseEntity<ApiResponse<RoomPolicyResponse>> update(
            @PathVariable Long policyId,
            @Valid @RequestBody UpdateRoomPolicyRequest request) {

        log.info("[RoomPolicyController] REST request to update policy ID: {}", policyId);

        RoomPolicyResponse response = roomPolicyService.update(policyId, request);

        log.info("[RoomPolicyController] Updated policy ID: {}", policyId);

        return ResponseFactory.ok("Room policy updated successfully", response);
    }

    @DeleteMapping("/policies/{policyId}")
    public ResponseEntity<Void> delete(@PathVariable Long policyId) {

        log.info("[RoomPolicyController] REST request to delete policy ID: {}", policyId);

        roomPolicyService.delete(policyId);

        log.info("[RoomPolicyController] Deleted policy ID: {}", policyId);

        return ResponseFactory.noContent();
    }
}
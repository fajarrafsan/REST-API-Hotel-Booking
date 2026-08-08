package com.room_service.room.controller.internal;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.room_service.common.ApiResponse;
import com.room_service.common.ResponseFactory;
import com.room_service.room.dto.room_policy.RefundPolicyResponse;
import com.room_service.room.service.room_policy.RoomPolicyService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/internal/rooms")
@RequiredArgsConstructor
public class RoomPolicyInternalController {

    private final RoomPolicyService roomPolicyService;

    @GetMapping("/{roomId}/policies/refund")
    public ResponseEntity<ApiResponse<RefundPolicyResponse>> getRefundPolicy(@PathVariable Long roomId) {
        log.info("[RoomPolicyInternalController] Fetch refund policy for roomId: {}", roomId);
        return ResponseFactory.ok("Refund policy retrieved successfully",
                roomPolicyService.getRefundPolicy(roomId));
    }
}

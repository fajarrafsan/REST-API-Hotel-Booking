package com.room_service.room.controller.internal;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.room_service.common.ApiResponse;
import com.room_service.common.ResponseFactory;
import com.room_service.room.dto.availability.ReleaseRoomAvailabilityRequest;
import com.room_service.room.dto.availability.ReserveRoomAvailabilityRequest;
import com.room_service.room.service.room_availability.RoomAvailabilityService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/internal/rooms")
@RequiredArgsConstructor
class RoomAvailabilityInternalController {

    private final RoomAvailabilityService roomAvailabilityService;

    @PostMapping("/{roomId}/availability/reserve")
    public ResponseEntity<ApiResponse<Void>> reserveAvailability(
            @PathVariable Long roomId,
            @Valid @RequestBody ReserveRoomAvailabilityRequest request) {
        log.info("[RoomAvailabilityInternalController] Reserve availability for roomId: {}", roomId);
        roomAvailabilityService.reserveAvailability(roomId, request);
        return ResponseFactory.ok("Room availability reserved successfully", null);
    }

    @PostMapping("/{roomId}/availability/release")
    public ResponseEntity<ApiResponse<Void>> releaseAvailability(
            @PathVariable Long roomId,
            @Valid @RequestBody ReleaseRoomAvailabilityRequest request) {
        log.info("[RoomAvailabilityInternalController] Release availability for roomId: {}", roomId);
        roomAvailabilityService.releaseAvailability(roomId, request);
        return ResponseFactory.ok("Room availability released successfully", null);
    }
}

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
import com.room_service.room.dto.room_composition.CreateRoomCompositionRequest;
import com.room_service.room.dto.room_composition.RoomCompositionResponse;
import com.room_service.room.dto.room_composition.UpdateRoomCompositionRequest;
import com.room_service.room.service.room_composition.RoomCompositionService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/admin/rooms")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class RoomCompositionController {

    private final RoomCompositionService roomCompositionService;

    @PostMapping("/{roomId}/composition")
    public ResponseEntity<ApiResponse<RoomCompositionResponse>> create(
            @PathVariable Long roomId,
            @Valid @RequestBody CreateRoomCompositionRequest request) {

        log.info("[RoomCompositionController] REST request to create composition for roomId: {}", roomId);

        RoomCompositionResponse response = roomCompositionService.create(roomId, request);

        log.info("[RoomCompositionController] Successfully created composition ID: {} for roomId: {}", 
                response.getId(), roomId);

        return ResponseFactory.created("Room composition created successfully", response);
    }

    @PatchMapping("/composition/{compositionId}")
    public ResponseEntity<ApiResponse<RoomCompositionResponse>> update(
            @PathVariable Long compositionId,
            @Valid @RequestBody UpdateRoomCompositionRequest request) {

        log.info("[RoomCompositionController] REST request to update composition ID: {}", compositionId);

        RoomCompositionResponse response = roomCompositionService.update(compositionId, request);

        log.info("[RoomCompositionController] Successfully updated composition ID: {}", compositionId);

        return ResponseFactory.ok("Room composition updated successfully", response);
    }

    @DeleteMapping("/composition/{compositionId}")
    public ResponseEntity<Void> delete(@PathVariable Long compositionId) {
        log.info("[RoomCompositionController] REST request to delete composition ID: {}", compositionId);

        roomCompositionService.delete(compositionId);

        log.info("[RoomCompositionController] Successfully deleted composition ID: {}", compositionId);

        return ResponseFactory.noContent();
    }
}
package com.room_service.room.controller.all;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.room_service.common.ApiResponse;
import com.room_service.common.ResponseFactory;
import com.room_service.room.dto.room_composition.RoomCompositionResponse;
import com.room_service.room.service.room_composition.RoomCompositionService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomCompositionPublicController {
    private final RoomCompositionService roomCompositionService;

    @GetMapping("/{roomId}/composition")
    public ResponseEntity<ApiResponse<List<RoomCompositionResponse>>> getByRoomId(@PathVariable Long roomId) {
        log.info("[RoomCompositionPublicController] REST request to get composition for roomId: {}", roomId);

        List<RoomCompositionResponse> response = roomCompositionService.getByRoomId(roomId);

        log.info("[RoomCompositionPublicController] Successfully retrieved {} compositions for roomId: {}", 
                response.size(), roomId);

        return ResponseFactory.ok("Room composition retrieved successfully", response);
    }
}

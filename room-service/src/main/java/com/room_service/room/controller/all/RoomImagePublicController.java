package com.room_service.room.controller.all;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.room_service.common.ApiResponse;
import com.room_service.common.ResponseFactory;
import com.room_service.room.dto.room_image.RoomImageResponse;
import com.room_service.room.service.room_image.RoomImageService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomImagePublicController {

    private final RoomImageService roomImageService;

    @GetMapping("/{roomId}/images")
    public ResponseEntity<ApiResponse<List<RoomImageResponse>>> getImages(@PathVariable Long roomId) {

        log.info("[RoomImagePublicController] REST request to get images for roomId: {}", roomId);

        List<RoomImageResponse> response = roomImageService.getImagesByRoomId(roomId);

        log.info("[RoomImagePublicController] Successfully retrieved {} images for roomId: {}", response.size(), roomId);

        return ResponseFactory.ok(
                "Room images retrieved successfully",
                response);
    }
}
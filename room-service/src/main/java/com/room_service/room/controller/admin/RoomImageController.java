package com.room_service.room.controller.admin;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.room_service.common.ApiResponse;
import com.room_service.common.ResponseFactory;
import com.room_service.room.dto.room_image.RoomImageResponse;
import com.room_service.room.dto.room_image.UpdateRoomImageRequest;
import com.room_service.room.service.room_image.RoomImageService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/admin/rooms")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class RoomImageController {
    private final RoomImageService roomImageService;

    @PostMapping(value = "/{roomId}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<List<RoomImageResponse>>> uploadImages(
            @PathVariable Long roomId,
            @RequestParam("files") List<MultipartFile> files,
            @RequestParam(value = "altTexts", required = false) List<String> altTexts) {
        
        int fileCount = (files != null) ? files.size() : 0;
        log.info("[RoomImageController] Received request to upload {} image(s) for roomId: {}", fileCount, roomId);

        List<RoomImageResponse> response = roomImageService.uploadImages(roomId, files, altTexts);

        log.info("[RoomImageController] Successfully uploaded {} image(s) for roomId: {}", response.size(), roomId);
        return ResponseFactory.created("Room images uploaded successfully", response);
    }

    @PatchMapping("/images/{imageId}")
    public ResponseEntity<ApiResponse<RoomImageResponse>> updateImage(
            @PathVariable Long imageId,
            @RequestBody UpdateRoomImageRequest request) {
        
        log.info("[RoomImageController] Received request to update image for imageId: {}", imageId);

        RoomImageResponse response = roomImageService.updateImage(imageId, request);

        log.info("[RoomImageController] Successfully updated image for imageId: {}", imageId);
        return ResponseFactory.ok("Room image updated successfully", response);
    }

    @PatchMapping("/images/{imageId}/primary")
    public ResponseEntity<ApiResponse<RoomImageResponse>> setPrimary(@PathVariable Long imageId) {
        
        log.info("[RoomImageController] Received request to set primary image for imageId: {}", imageId);

        RoomImageResponse response = roomImageService.setPrimaryImage(imageId);

        log.info("[RoomImageController] Successfully set primary image for imageId: {}", imageId);
        return ResponseFactory.ok("Primary room image updated successfully", response);
    }

    @DeleteMapping("/images/{imageId}")
    public ResponseEntity<Void> deleteImage(@PathVariable Long imageId) {
        
        log.info("[RoomImageController] Received request to delete image for imageId: {}", imageId);

        roomImageService.deleteImage(imageId);

        log.info("[RoomImageController] Successfully deleted image for imageId: {}", imageId);
        return ResponseEntity.noContent().build();
    }
}

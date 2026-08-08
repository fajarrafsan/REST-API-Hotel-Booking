package com.room_service.room.controller.admin;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.room_service.common.ApiResponse;
import com.room_service.common.ResponseFactory;
import com.room_service.room.dto.amenity.AssignRoomAmenitiesRequest;
import com.room_service.room.dto.amenity.RoomAmenityResponse;
import com.room_service.room.service.room_amenity.RoomAmenityService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/admin/rooms")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class RoomAmenityController {

    private final RoomAmenityService roomAmenityService;

    @PostMapping("/{roomId}/amenities")
    public ResponseEntity<ApiResponse<List<RoomAmenityResponse>>> assignAmenities(
            @PathVariable Long roomId,
            @Valid @RequestBody AssignRoomAmenitiesRequest request) {

        log.info("[RoomAmenityController] REST request to assign amenities to roomId: {}", roomId);

        List<RoomAmenityResponse> response = roomAmenityService.assign(roomId, request);

        log.info("[RoomAmenityController] Successfully assigned {} amenities to roomId: {}", response.size(), roomId);

        return ResponseFactory.created(
                "Room amenities assigned successfully",
                response);
    }

    @PostMapping("/{roomId}/amenities/replace")
    public ResponseEntity<ApiResponse<List<RoomAmenityResponse>>> replaceAmenities(
            @PathVariable Long roomId,
            @Valid @RequestBody AssignRoomAmenitiesRequest request) {

        log.info("[RoomAmenityController] REST request to replace amenities for roomId: {}", roomId);

        List<RoomAmenityResponse> response = roomAmenityService.replace(roomId, request);

        log.info("[RoomAmenityController] Successfully replaced amenities for roomId: {}", roomId);

        return ResponseFactory.ok(
                "Room amenities replaced successfully",
                response);
    }

    @DeleteMapping("/{roomId}/amenities/{amenityId}")
    public ResponseEntity<Void> removeAmenity(
            @PathVariable Long roomId,
            @PathVariable Long amenityId) {

        log.info("[RoomAmenityController] REST request to remove amenityId: {} from roomId: {}", amenityId, roomId);

        roomAmenityService.remove(roomId, amenityId);

        log.info("[RoomAmenityController] Successfully removed amenityId: {} from roomId: {}", amenityId, roomId);

        return ResponseFactory.noContent();
    }
}

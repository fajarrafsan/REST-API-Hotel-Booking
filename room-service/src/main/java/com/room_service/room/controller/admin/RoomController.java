package com.room_service.room.controller.admin;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.room_service.common.ApiResponse;
import com.room_service.common.ResponseFactory;
import com.room_service.room.dto.room.CreateRoomRequest;
import com.room_service.room.dto.room.RoomResponse;
import com.room_service.room.dto.room.UpdateRoomRequest;
import com.room_service.room.service.room.RoomService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/admin/hotels")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class RoomController {

    private final RoomService roomService;

    @PostMapping("/{hotelId}/rooms")
    public ResponseEntity<ApiResponse<RoomResponse>> createRoom(
            @PathVariable Long hotelId,
            @Valid @RequestBody CreateRoomRequest request) {
        
        log.info("[RoomController] Received request to create room for hotelId: {}", hotelId);
        
        RoomResponse response = roomService.createRoom(hotelId, request);
        
        log.info("[RoomController] Successfully created room for hotelId: {}", hotelId);
        return ResponseFactory.created("Room created successfully", response);
    }

    @GetMapping("/{hotelId}/rooms")
    public ResponseEntity<ApiResponse<List<RoomResponse>>> getRoomsByHotelId(@PathVariable Long hotelId) {
        
        log.info("[RoomController] Received request to fetch all rooms for hotelId: {}", hotelId);
        
        List<RoomResponse> response = roomService.getRoomsByHotelId(hotelId);
        
        log.info("[RoomController] Successfully retrieved {} room(s) for hotelId: {}", response.size(), hotelId);
        return ResponseFactory.ok("Rooms retrieved successfully", response);
    }

    @GetMapping("/rooms/{roomId}")
    public ResponseEntity<ApiResponse<RoomResponse>> getRoomById(@PathVariable Long roomId) {
        
        log.info("[RoomController] Received request to fetch room details for roomId: {}", roomId);
        
        RoomResponse response = roomService.getRoomById(roomId);
        
        log.info("[RoomController] Successfully retrieved room details for roomId: {}", roomId);
        return ResponseFactory.ok("Room retrieved successfully", response);
    }

    @PatchMapping("/rooms/{roomId}")
    public ResponseEntity<ApiResponse<RoomResponse>> updateRoom(
            @PathVariable Long roomId,
            @RequestBody UpdateRoomRequest request) {
        
        log.info("[RoomController] Received request to update room for roomId: {}", roomId);
        
        RoomResponse response = roomService.updateRoom(roomId, request);
        
        log.info("[RoomController] Successfully updated room for roomId: {}", roomId);
        return ResponseFactory.ok("Room updated successfully", response);
    }

    @DeleteMapping("/rooms/{roomId}")
    public ResponseEntity<Void> deleteRoom(@PathVariable Long roomId) {
        
        log.info("[RoomController] Received request to delete room for roomId: {}", roomId);
        
        roomService.deleteRoom(roomId);
        
        log.info("[RoomController] Successfully deleted room for roomId: {}", roomId);
        return ResponseFactory.noContent();
    }
}
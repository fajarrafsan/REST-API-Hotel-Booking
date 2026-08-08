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
import com.room_service.room.dto.room_price.CreateRoomPriceRequest;
import com.room_service.room.dto.room_price.RoomPriceResponse;
import com.room_service.room.dto.room_price.UpdateRoomPriceRequest;
import com.room_service.room.service.room_price.RoomPriceService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/admin/rooms")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class RoomPriceController {

    private final RoomPriceService roomPriceService;

    @PostMapping("/{roomId}/prices")
    public ResponseEntity<ApiResponse<RoomPriceResponse>> create(
            @PathVariable Long roomId,
            @Valid @RequestBody CreateRoomPriceRequest request) {

        log.info("[RoomPriceController] REST request to create price override for roomId: {}", roomId);

        RoomPriceResponse response = roomPriceService.create(roomId, request);

        log.info("[RoomPriceController] Successfully created price override ID: {} for roomId: {}",
                response.getId(), roomId);

        return ResponseFactory.created("Room price created successfully", response);
    }

    @PatchMapping("/prices/{priceId}")
    public ResponseEntity<ApiResponse<RoomPriceResponse>> update(
            @PathVariable Long priceId,
            @Valid @RequestBody UpdateRoomPriceRequest request) {

        log.info("[RoomPriceController] REST request to update price override ID: {}", priceId);

        RoomPriceResponse response = roomPriceService.update(priceId, request);

        log.info("[RoomPriceController] Successfully updated price override ID: {}", priceId);

        return ResponseFactory.ok("Room price updated successfully", response);
    }

    @DeleteMapping("/prices/{priceId}")
    public ResponseEntity<Void> delete(@PathVariable Long priceId) {
        log.info("[RoomPriceController] REST request to delete price override ID: {}", priceId);

        roomPriceService.delete(priceId);

        log.info("[RoomPriceController] Successfully deleted price override ID: {}", priceId);

        return ResponseFactory.noContent();
    }
}

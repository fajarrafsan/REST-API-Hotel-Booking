package com.room_service.room.controller.internal;

import com.room_service.common.ApiResponse;
import com.room_service.common.ResponseFactory;
import com.room_service.room.dto.room_unit.RoomUnitResponse;
import com.room_service.room.model.roomUnit.RoomUnitStatus;
import com.room_service.room.service.room_unit.RoomUnitService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/internal/rooms/units")
@RequiredArgsConstructor
public class RoomUnitInternalController {

    private final RoomUnitService roomUnitService;

    @GetMapping("/{unitId}")
    public ResponseEntity<RoomUnitResponse> getUnit(@PathVariable Long unitId) {
        return ResponseEntity.ok(roomUnitService.getUnitById(unitId));
    }

    @GetMapping("/{unitId}/hotel-id")
    public ResponseEntity<Long> getUnitHotelId(@PathVariable Long unitId) {
        return ResponseEntity.ok(roomUnitService.getHotelIdByUnitId(unitId));
    }

    @PutMapping("/{unitId}/status")
    public ResponseEntity<ApiResponse<Void>> updateUnitStatus(
            @PathVariable Long unitId,
            @RequestParam RoomUnitStatus status) {
        log.info("[RoomUnitInternalController] Request update unit status. UnitId: {}, Status: {}", unitId, status);
        roomUnitService.updateRoomUnitStatus(unitId, status);
        return ResponseFactory.ok("Room unit status updated successfully", null);
    }

    @PostMapping("/{unitId}/occupy")
    public ResponseEntity<ApiResponse<Void>> occupy(
            @PathVariable Long unitId,
            @RequestParam Long assignedToBookingId) {
        log.info("[RoomUnitInternalController] Occupy unit {} for booking {}", unitId, assignedToBookingId);
        roomUnitService.markAsOccupied(unitId);
        return ResponseFactory.ok("Room unit status updated to OCCUPIED", null);
    }

    @PostMapping("/{unitId}/checkout")
    public ResponseEntity<ApiResponse<Void>> checkout(
            @PathVariable Long unitId,
            @RequestParam(required = false) Long bookingId) {
        log.info("[RoomUnitInternalController] Checkout unit {} for booking {}", unitId, bookingId);
        roomUnitService.checkoutRoomUnit(unitId, bookingId);
        return ResponseFactory.ok("Room unit status updated to DIRTY", null);
    }
}

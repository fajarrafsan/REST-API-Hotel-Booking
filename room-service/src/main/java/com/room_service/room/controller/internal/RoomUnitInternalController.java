package com.room_service.room.controller.internal;

import com.room_service.common.ApiResponse;
import com.room_service.common.ResponseFactory;
import com.room_service.room.model.roomUnit.RoomUnit;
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

    @PutMapping("/{unitId}/status")
    public ResponseEntity<ApiResponse<Void>> updateUnitStatus(
            @PathVariable Long unitId,
            @RequestParam RoomUnitStatus status) {
        log.info("[RoomUnitInternalController] Request update unit status. UnitId: {}, Status: {}", unitId, status);
        roomUnitService.updateRoomUnitStatus(unitId, status);
        return ResponseFactory.ok("Room unit status updated successfully", null);
    }
}

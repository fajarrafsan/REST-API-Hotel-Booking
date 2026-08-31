package com.room_service.room.service.room_unit;

import java.util.List;

import com.room_service.room.dto.room_unit.BulkCreateRoomUnitRequest;
import com.room_service.room.dto.room_unit.CreateRoomUnitRequest;
import com.room_service.room.dto.room_unit.RoomInventorySummaryResponse;
import com.room_service.room.dto.room_unit.RoomUnitResponse;
import com.room_service.room.dto.room_unit.UpdateRoomUnitRequest;

public interface RoomUnitService {
    RoomUnitResponse createUnit(Long roomId, CreateRoomUnitRequest request);

    List<RoomUnitResponse> bulkCreateUnits(Long roomId, BulkCreateRoomUnitRequest request);

    List<RoomUnitResponse> getUnitsByRoomId(Long roomId);

    RoomUnitResponse getUnitById(Long unitId);

    Long getHotelIdByUnitId(Long unitId);

    /** System-wide physical unit counts, for the admin dashboard's capacity KPIs. */
    RoomInventorySummaryResponse getInventorySummary();

    RoomUnitResponse updateUnit(Long unitId, UpdateRoomUnitRequest request);

    void deleteUnit(Long unitId);

    void markAllUnitsOutOfOrder(Long roomId);

    void markAsOccupied(Long roomUnitId);

    void checkoutRoomUnit(Long roomUnitId, Long bookingId);

    RoomUnitResponse updateRoomUnitStatus(Long unitId, com.room_service.room.model.roomUnit.RoomUnitStatus status);
}

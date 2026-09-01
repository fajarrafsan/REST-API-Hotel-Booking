package com.room_service.room.mapper;

import org.springframework.stereotype.Component;

import com.room_service.room.dto.room_unit.CreateRoomUnitRequest;
import com.room_service.room.dto.room_unit.RoomUnitResponse;
import com.room_service.room.model.room.Room;
import com.room_service.room.model.roomUnit.RoomUnit;
import com.room_service.room.model.roomUnit.RoomUnitStatus;

@Component
public class RoomUnitMapper {
    public RoomUnit toEntity(Room room, CreateRoomUnitRequest request) {
        return RoomUnit.builder()
                .room(room)
                .roomNumber(request.getRoomNumber())
                .floor(request.getFloor())
                .status(request.getStatus() != null ? request.getStatus() : RoomUnitStatus.AVAILABLE)
                .notes(request.getNotes())
                .build();
    }

    public RoomUnitResponse toResponse(RoomUnit unit) {
        return toResponse(unit, null, null);
    }

    public RoomUnitResponse toResponse(RoomUnit unit, Long roomId, String roomName) {
        Long resolvedRoomId = roomId != null ? roomId : unit.getRoom().getId();
        String resolvedRoomName = roomName != null ? roomName : unit.getRoom().getRoomName();

        return RoomUnitResponse.builder()
                .id(unit.getId())
                .roomId(resolvedRoomId)
                .hotelId(unit.getRoom().getHotelId())
                .roomName(resolvedRoomName)
                .roomNumber(unit.getRoomNumber())
                .floor(unit.getFloor())
                .status(unit.getStatus())
                .notes(unit.getNotes())
                .createdAt(unit.getCreatedAt())
                .updatedAt(unit.getUpdatedAt())
                .build();
    }
}

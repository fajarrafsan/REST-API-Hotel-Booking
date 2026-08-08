package com.room_service.room.mapper;

import org.springframework.stereotype.Component;

import com.room_service.room.dto.availability.RoomAvailabilityResponse;
import com.room_service.room.model.room_availability.RoomAvailability;

@Component
public class RoomAvailabilityMapper {

    public RoomAvailabilityResponse toResponse(RoomAvailability availability) {
        return toResponse(availability, null, null);
    }

    public RoomAvailabilityResponse toResponse(RoomAvailability availability,
            Long roomId, String roomName) {
        Long resolvedRoomId = roomId != null ? roomId : availability.getRoom().getId();
        String resolvedRoomName = roomName != null ? roomName : availability.getRoom().getRoomName();

        return RoomAvailabilityResponse.builder()
                .id(availability.getId())
                .roomId(resolvedRoomId)
                .roomName(resolvedRoomName)
                .availabilityDate(availability.getAvailabilityDate())
                .totalInventory(availability.getTotalInventory())
                .availableInventory(availability.getAvailableInventory())
                .reservedInventory(availability.getReservedInventory())
                .maintenanceInventory(availability.getMaintenanceInventory())
                .status(availability.getStatus())
                .notes(availability.getNotes())
                .createdAt(availability.getCreatedAt())
                .updatedAt(availability.getUpdatedAt())
                .build();
    }
}

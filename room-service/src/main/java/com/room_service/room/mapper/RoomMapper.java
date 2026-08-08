package com.room_service.room.mapper;

import org.springframework.stereotype.Component;

import com.room_service.room.client.HotelSummaryResponse;
import com.room_service.room.dto.room.CreateRoomRequest;
import com.room_service.room.dto.room.RoomResponse;
import com.room_service.room.dto.room.UpdateRoomRequest;
import com.room_service.room.model.room.Room;
import com.room_service.room.model.room.RoomStatus;

@Component
public class RoomMapper {
    public Room toEntity(Long hotelId, CreateRoomRequest request) {
        return Room.builder()
                .hotelId(hotelId)
                .roomName(request.getRoomName())
                .description(request.getDescription())
                .basePrice(request.getBasePrice())
                .maxOccupancy(request.getMaxOccupancy())
                .capacityAdult(request.getCapacityAdult())
                .capacityChild(request.getCapacityChild())
                .totalBeds(request.getTotalBeds())
                .roomSize(request.getRoomSize())
                .roomSizeUnit(request.getRoomSizeUnit())
                .viewType(request.getViewType())
                .status(RoomStatus.ACTIVE)
                .build();
    }

    public RoomResponse toResponse(Room room, HotelSummaryResponse hotel) {
        return RoomResponse.builder()
                .id(room.getId())
                .hotelId(room.getHotelId())
                .hotelName(hotel != null ? hotel.name() : null)
                .roomName(room.getRoomName())
                .description(room.getDescription())
                .basePrice(room.getBasePrice())
                .maxOccupancy(room.getMaxOccupancy())
                .capacityAdult(room.getCapacityAdult())
                .capacityChild(room.getCapacityChild())
                .totalBeds(room.getTotalBeds())
                .roomSize(room.getRoomSize())
                .roomSizeUnit(room.getRoomSizeUnit())
                .viewType(room.getViewType())
                .status(room.getStatus())
                .createdAt(room.getCreatedAt())
                .updatedAt(room.getUpdatedAt())
                .build();
    }

    public RoomResponse toResponse(Room room) {
        return toResponse(room, null);
    }

    public void updateEntityFromRequest(UpdateRoomRequest request, Room room) {

        if (request.getRoomName() != null) {
            room.setRoomName(request.getRoomName());
        }
        if (request.getDescription() != null) {
            room.setDescription(request.getDescription());
        }
        if (request.getBasePrice() != null) {
            room.setBasePrice(request.getBasePrice());
        }
        if (request.getMaxOccupancy() != null) {
            room.setMaxOccupancy(request.getMaxOccupancy());
        }
        if (request.getCapacityAdult() != null) {
            room.setCapacityAdult(request.getCapacityAdult());
        }
        if (request.getCapacityChild() != null) {
            room.setCapacityChild(request.getCapacityChild());
        }
        if (request.getTotalBeds() != null) {
            room.setTotalBeds(request.getTotalBeds());
        }
        if (request.getRoomSize() != null) {
            room.setRoomSize(request.getRoomSize());
        }
        if (request.getRoomSizeUnit() != null) {
            room.setRoomSizeUnit(request.getRoomSizeUnit());
        }
        if (request.getViewType() != null) {
            room.setViewType(request.getViewType());
        }
        if (request.getStatus() != null) {
            room.setStatus(request.getStatus());
        }

    }
}

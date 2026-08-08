package com.room_service.room.mapper;

import org.springframework.stereotype.Component;

import com.room_service.room.dto.room_composition.CreateRoomCompositionRequest;
import com.room_service.room.dto.room_composition.RoomCompositionResponse;
import com.room_service.room.dto.room_composition.UpdateRoomCompositionRequest;
import com.room_service.room.model.room.Room;
import com.room_service.room.model.room_composition.RoomComposition;

@Component
public class RoomCompositionMapper {
    public RoomComposition toEntity(Room room, CreateRoomCompositionRequest request) {
        return RoomComposition.builder()
                .room(room)
                .areaType(request.getAreaType())
                .label(request.getLabel())
                .itemType(request.getItemType())
                .quantity(request.getQuantity())
                .isOptional(request.getIsOptional())
                .displayOrder(request.getDisplayOrder())
                .notes(request.getNotes())
                .build();
    }

    public RoomCompositionResponse toResponse(RoomComposition composition) {
        return RoomCompositionResponse.builder()
                .id(composition.getId())
                .roomId(composition.getRoom().getId())
                .roomName(composition.getRoom().getRoomName())
                .areaType(composition.getAreaType())
                .label(composition.getLabel())
                .itemType(composition.getItemType())
                .quantity(composition.getQuantity())
                .isOptional(composition.getIsOptional())
                .displayOrder(composition.getDisplayOrder())
                .notes(composition.getNotes())
                .createdAt(composition.getCreatedAt())
                .updatedAt(composition.getUpdatedAt())
                .build();
    }

    public void updateEntityFromRequest(UpdateRoomCompositionRequest request, RoomComposition composition) {
        if (request.getAreaType() != null) {
            composition.setAreaType(request.getAreaType());
        }
        if (request.getLabel() != null && !request.getLabel().isBlank()) {
            composition.setLabel(request.getLabel());
        }
        if (request.getItemType() != null) {
            composition.setItemType(request.getItemType());
        }
        if (request.getQuantity() != null) {
            composition.setQuantity(request.getQuantity());
        }
        if (request.getIsOptional() != null) {
            composition.setIsOptional(request.getIsOptional());
        }
        if (request.getDisplayOrder() != null) {
            composition.setDisplayOrder(request.getDisplayOrder());
        }
        if (request.getNotes() != null) {
            composition.setNotes(request.getNotes());
        }
    }
}

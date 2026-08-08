package com.room_service.room.dto.room_composition;

import com.room_service.room.model.room_composition.RoomAreaType;
import com.room_service.room.model.room_composition.RoomItemType;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateRoomCompositionRequest {
    private RoomAreaType areaType;
    private String label;
    private RoomItemType itemType;
    private Integer quantity;
    private Boolean isOptional;
    private Integer displayOrder;

    @Size(max = 500)
    private String notes;
}

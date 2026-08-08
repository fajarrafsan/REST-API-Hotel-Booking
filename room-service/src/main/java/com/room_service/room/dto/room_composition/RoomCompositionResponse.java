package com.room_service.room.dto.room_composition;

import java.time.LocalDateTime;

import com.room_service.room.model.room_composition.RoomAreaType;
import com.room_service.room.model.room_composition.RoomItemType;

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
public class RoomCompositionResponse {
    private Long id;
    private Long roomId;
    private String roomName;
    private RoomAreaType areaType;
    private String label;
    private RoomItemType itemType;
    private Integer quantity;
    private Boolean isOptional;
    private Integer displayOrder;
    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

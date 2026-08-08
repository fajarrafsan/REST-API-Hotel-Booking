package com.room_service.room.dto.room;

import java.math.BigDecimal;

import com.room_service.room.model.room.RoomStatus;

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
public class UpdateRoomRequest {
    private String roomName;
    private String description;
    private BigDecimal basePrice;
    private Integer maxOccupancy;
    private Integer capacityAdult;
    private Integer capacityChild;
    private Integer totalBeds;
    private Double roomSize;
    private String roomSizeUnit;
    private String viewType;
    private RoomStatus status;
}

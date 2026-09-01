package com.room_service.room.dto.room_unit;

import java.time.LocalDateTime;

import com.room_service.room.model.roomUnit.RoomUnitStatus;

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
public class RoomUnitResponse {

    private Long id;
    private Long roomId;
    private Long hotelId;
    private String roomName;
    private String roomNumber;
    private Integer floor;
    private RoomUnitStatus status;
    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

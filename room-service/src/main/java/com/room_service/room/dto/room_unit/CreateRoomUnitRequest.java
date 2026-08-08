package com.room_service.room.dto.room_unit;

import com.room_service.room.model.roomUnit.RoomUnitStatus;

import jakarta.validation.constraints.NotBlank;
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
public class CreateRoomUnitRequest {

    @NotBlank(message = "Room number is required")
    @Size(max = 50)
    private String roomNumber;

    private Integer floor;

    private RoomUnitStatus status;

    @Size(max = 500)
    private String notes;
}
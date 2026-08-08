package com.room_service.room.dto.availability;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.room_service.room.model.room_availability.RoomAvailabilityStatus;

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
public class RoomAvailabilityResponse {
    private Long id;
    private Long roomId;
    private String roomName;

    private LocalDate availabilityDate;

    private Integer totalInventory;
    private Integer availableInventory;
    private Integer reservedInventory;
    private Integer maintenanceInventory;

    private RoomAvailabilityStatus status;
    private String notes;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

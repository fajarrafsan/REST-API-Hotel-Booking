package com.room_service.room.dto.availability;

import java.time.LocalDate;

import com.room_service.room.model.room_availability.RoomAvailabilityStatus;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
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
public class RoomAvailabilityUpsertRequest {
    @NotNull(message = "Availability date is required")
    @FutureOrPresent(message = "Availability date cannot be in the past")
    private LocalDate availabilityDate;

    @NotNull(message = "Reserved inventory is required")
    @Min(value = 0, message = "Reserved inventory cannot be negative")
    private Integer reservedInventory;

    @NotNull(message = "Maintenance inventory is required")
    @Min(value = 0, message = "Maintenance inventory cannot be negative")
    private Integer maintenanceInventory;

    private RoomAvailabilityStatus status;

    private String notes;
}

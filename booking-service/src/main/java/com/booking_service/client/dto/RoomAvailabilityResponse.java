package com.booking_service.client.dto;

import java.time.LocalDate;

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
    private LocalDate availabilityDate;
    private Integer totalInventory;
    private Integer availableInventory;
    private Integer reservedInventory;
    private Integer maintenanceInventory;
    private String status;
    private String notes;
}
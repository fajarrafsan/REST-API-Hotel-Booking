package com.room_service.room.client.dto;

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
public class CreateHousekeepingTaskRequest {
    private Long roomUnitId;
    private Long bookingId;
    private Long hotelId;
    private String taskType;
    private String notes;
}

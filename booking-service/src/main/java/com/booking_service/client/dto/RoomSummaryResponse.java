package com.booking_service.client.dto;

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
public class RoomSummaryResponse {
    private Long id;
    private Long hotelId;
    private String roomName;
    private Integer capacityAdult;
    private Integer capacityChild;
    private Integer maxOccupancy;
    private String status;
}
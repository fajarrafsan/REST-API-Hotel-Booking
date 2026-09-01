package com.booking_service.client.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Minimal room-unit projection used by booking lifecycle commands.
 *
 * <p>The booking service validates the unit before asking room-service to
 * mutate it, while room-service still performs the authoritative locked
 * status transition.</p>
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomUnitSummaryResponse {
    private Long id;
    private Long roomId;
    private Long hotelId;
    private String roomNumber;
    private String status;
}

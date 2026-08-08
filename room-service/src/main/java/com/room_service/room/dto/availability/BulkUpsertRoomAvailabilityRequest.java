package com.room_service.room.dto.availability;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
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
public class BulkUpsertRoomAvailabilityRequest {

    @NotEmpty(message = "Availability items are required")
    private List<@Valid RoomAvailabilityUpsertRequest> items;
}
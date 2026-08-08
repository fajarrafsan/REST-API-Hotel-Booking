package com.room_service.room.dto.amenity;

import java.util.List;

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
public class AssignRoomAmenitiesRequest {
    @NotEmpty(message = "Amenity IDs are required")
    private List<Long> amenityIds;
}

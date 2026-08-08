package com.room_service.room.dto.amenity;

import java.util.List;

import com.room_service.room.model.amenity.AmenityGroup;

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
public class RoomAmenityGroupResponse {
    private AmenityGroup amenityGroup;
    private List<RoomAmenityResponse> items;
}

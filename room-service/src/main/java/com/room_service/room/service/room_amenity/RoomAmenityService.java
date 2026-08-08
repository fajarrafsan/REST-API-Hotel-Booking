package com.room_service.room.service.room_amenity;

import java.util.List;

import com.room_service.room.dto.amenity.AssignRoomAmenitiesRequest;
import com.room_service.room.dto.amenity.RoomAmenityGroupResponse;
import com.room_service.room.dto.amenity.RoomAmenityResponse;

public interface RoomAmenityService {
    List<RoomAmenityResponse> assign(Long roomId, AssignRoomAmenitiesRequest request);
    List<RoomAmenityResponse> replace(Long roomId, AssignRoomAmenitiesRequest request);
    List<RoomAmenityResponse> getByRoomId(Long roomId);
    List<RoomAmenityResponse> getTopByRoomId(Long roomId);
    List<RoomAmenityGroupResponse> getGroupedByRoomId(Long roomId);
    void remove(Long roomId, Long amenityId);
}

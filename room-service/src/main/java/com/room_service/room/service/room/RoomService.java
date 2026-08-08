package com.room_service.room.service.room;

import java.util.List;

import com.room_service.room.dto.room.CreateRoomRequest;
import com.room_service.room.dto.room.RoomResponse;
import com.room_service.room.dto.room.UpdateRoomRequest;



public interface RoomService {
    RoomResponse createRoom(Long hotelId, CreateRoomRequest request);

    List<RoomResponse> getRoomsByHotelId(Long hotelId);

    RoomResponse getRoomById(Long roomId);

    RoomResponse updateRoom(Long roomId, UpdateRoomRequest request);

    void deleteRoom(Long roomId);

    org.springframework.data.domain.Page<RoomResponse> searchRooms(Long hotelId, String keyword, Integer minCapacity, java.math.BigDecimal maxPrice, org.springframework.data.domain.Pageable pageable);
}

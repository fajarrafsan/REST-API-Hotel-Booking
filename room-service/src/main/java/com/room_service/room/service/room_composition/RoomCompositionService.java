package com.room_service.room.service.room_composition;

import java.util.List;

import com.room_service.room.dto.room_composition.CreateRoomCompositionRequest;
import com.room_service.room.dto.room_composition.RoomCompositionResponse;
import com.room_service.room.dto.room_composition.UpdateRoomCompositionRequest;

public interface RoomCompositionService {
    RoomCompositionResponse create(Long roomId, CreateRoomCompositionRequest request);

    List<RoomCompositionResponse> getByRoomId(Long roomId);

    RoomCompositionResponse update(Long compositionId, UpdateRoomCompositionRequest request);

    void delete(Long compositionId);

}

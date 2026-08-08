package com.room_service.room.service.room_availability;

import java.time.LocalDate;
import java.util.List;

import com.room_service.room.dto.availability.BulkUpsertRoomAvailabilityRequest;
import com.room_service.room.dto.availability.ReleaseRoomAvailabilityRequest;
import com.room_service.room.dto.availability.ReserveRoomAvailabilityRequest;
import com.room_service.room.dto.availability.RoomAvailabilityResponse;
import com.room_service.room.dto.availability.RoomAvailabilityUpsertRequest;
import com.room_service.room.dto.availability.UpdateRoomAvailabilityRequest;

public interface RoomAvailabilityService {
    RoomAvailabilityResponse upsertAvailability(Long roomId, RoomAvailabilityUpsertRequest request);

    List<RoomAvailabilityResponse> bulkUpsertAvailability(Long roomId, BulkUpsertRoomAvailabilityRequest request);

    List<RoomAvailabilityResponse> getByRoomIdAndDateRange(Long roomId, LocalDate from, LocalDate to);

    RoomAvailabilityResponse updateAvailability(Long availabilityId, UpdateRoomAvailabilityRequest request);

    void deleteAvailability(Long availabilityId);

    void recalculateAvailabilityByRoomId(Long roomId);

    void reserveAvailability(Long roomId, ReserveRoomAvailabilityRequest request);

    void releaseAvailability(Long roomId, ReleaseRoomAvailabilityRequest request);
}

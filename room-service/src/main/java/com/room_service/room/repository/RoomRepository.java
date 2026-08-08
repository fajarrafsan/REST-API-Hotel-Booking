package com.room_service.room.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.room_service.room.model.room.Room;
import com.room_service.room.model.room.RoomStatus;

public interface RoomRepository extends JpaRepository<Room, Long>, org.springframework.data.jpa.repository.JpaSpecificationExecutor<Room> {
    List<Room> findByHotelIdAndStatusNotOrderByCreatedAtDesc(Long hotelId, RoomStatus status);

    boolean existsByHotelIdAndRoomNameIgnoreCaseAndStatusNot(
            Long hotelId,
            String roomName,
            RoomStatus status
    );
}

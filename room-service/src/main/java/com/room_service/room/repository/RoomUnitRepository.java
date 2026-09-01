package com.room_service.room.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.room_service.room.model.roomUnit.RoomUnit;
import com.room_service.room.model.roomUnit.RoomUnitStatus;

import jakarta.persistence.LockModeType;

public interface RoomUnitRepository extends JpaRepository<RoomUnit, Long> {
        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("SELECT ru FROM RoomUnit ru JOIN FETCH ru.room WHERE ru.id = :id")
        Optional<RoomUnit> findByIdForUpdate(@Param("id") Long id);

        List<RoomUnit> findByRoom_IdAndStatusNotOrderByRoomNumberAsc(Long roomId, RoomUnitStatus status);

        List<RoomUnit> findByRoom_IdOrderByRoomNumberAsc(Long roomId);

        Optional<RoomUnit> findByRoom_IdAndRoomNumberIgnoreCaseAndStatusNot(
                        Long roomId,
                        String roomNumber,
                        RoomUnitStatus status);

        boolean existsByRoom_IdAndRoomNumberIgnoreCaseAndStatusNot(
                        Long roomId,
                        String roomNumber,
                        RoomUnitStatus status);

        boolean existsByRoom_IdAndRoomNumberIgnoreCase(Long roomId, String roomNumber);

        long countByRoom_IdAndStatusNot(Long roomId, RoomUnitStatus status);

        long countByRoom_IdAndStatus(Long roomId, RoomUnitStatus status);

        @Query("SELECT ru.roomNumber FROM RoomUnit ru WHERE ru.room.id = :roomId AND ru.status <> :status ORDER BY ru.roomNumber ASC")
        List<String> findRoomNumbersByRoom_IdAndStatusNot(
                        @Param("roomId") Long roomId,
                        @Param("status") RoomUnitStatus status);

        long countByRoom_IdAndStatusIn(Long roomId, Collection<RoomUnitStatus> statuses);

        /**
         * System-wide physical unit counts for the admin dashboard, so capacity and
         * occupancy are read from the real unit inventory instead of being estimated
         * on the client. DELETED units are never counted as capacity.
         */
        long countByStatusNot(RoomUnitStatus status);

        long countByStatusIn(Collection<RoomUnitStatus> statuses);

        @Query("SELECT COUNT(DISTINCT ru.room.id) FROM RoomUnit ru WHERE ru.status <> :excludedStatus")
        long countDistinctRoomsWithUnits(@Param("excludedStatus") RoomUnitStatus excludedStatus);

        @Modifying
        @Query("UPDATE RoomUnit r SET r.status = :newStatus WHERE r.room.id = :roomId AND r.status <> :excludedStatus")
        void updateStatusByRoomId(
                        @Param("roomId") Long roomId,
                        @Param("newStatus") RoomUnitStatus newStatus,
                        @Param("excludedStatus") RoomUnitStatus excludedStatus);
}

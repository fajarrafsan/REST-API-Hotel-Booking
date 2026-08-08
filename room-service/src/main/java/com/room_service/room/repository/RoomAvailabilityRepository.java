package com.room_service.room.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import com.room_service.room.model.room_availability.RoomAvailability;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;

public interface RoomAvailabilityRepository extends JpaRepository<RoomAvailability, Long> {
    Optional<RoomAvailability> findByRoom_IdAndAvailabilityDate(Long roomId, LocalDate availabilityDate);

    List<RoomAvailability> findByRoom_IdAndAvailabilityDateInOrderByAvailabilityDateAsc(
            Long roomId, List<LocalDate> dates);

    List<RoomAvailability> findByRoom_IdAndAvailabilityDateGreaterThanEqualOrderByAvailabilityDateAsc(Long roomId,
            LocalDate date);

    List<RoomAvailability> findByRoom_IdAndAvailabilityDateBetweenOrderByAvailabilityDateAsc(
            Long roomId, LocalDate from, LocalDate to);

    boolean existsByRoom_IdAndAvailabilityDate(Long roomId, LocalDate availabilityDate);

    @Transactional
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({
            @QueryHint(name = "jakarta.persistence.lock.timeout", value = "5000")
    })
    @Query("SELECT r FROM RoomAvailability r WHERE r.room.id = :roomId AND r.availabilityDate IN :dates ORDER BY r.availabilityDate ASC")
    List<RoomAvailability> findAndLockByRoomIdAndDates(@Param("roomId") Long roomId,
            @Param("dates") List<LocalDate> dates);
}

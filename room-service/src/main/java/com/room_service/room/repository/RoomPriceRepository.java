package com.room_service.room.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.room_service.room.model.room_price.RoomPrice;
import com.room_service.room.model.room_price.RoomPriceStatus;

public interface RoomPriceRepository extends JpaRepository<RoomPrice, Long> {
        boolean existsByRoom_Id(Long roomId);

        List<RoomPrice> findByRoom_IdAndStatusOrderByStartDateAsc(Long roomId, RoomPriceStatus status);

        List<RoomPrice> findByRoom_IdAndStatusNotOrderByStartDateAsc(Long roomId, RoomPriceStatus status);

        Optional<RoomPrice> findFirstByRoom_IdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByStartDateDesc(
                        Long roomId,
                        RoomPriceStatus status,
                        LocalDate date1,
                        LocalDate date2);

        boolean existsByRoom_IdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        Long roomId,
                        RoomPriceStatus status,
                        LocalDate endDate,
                        LocalDate startDate);

        @Query("SELECT CASE WHEN COUNT(p) > 0 THEN true ELSE false END FROM RoomPrice p " +
                        "WHERE p.room.id = :roomId AND p.id <> :priceId AND p.status = :status " +
                        "AND p.startDate <= :endDate AND p.endDate >= :startDate")
        boolean existsOverlappingPriceExcludingId(
                        @Param("roomId") Long roomId,
                        @Param("priceId") Long priceId,
                        @Param("status") RoomPriceStatus status,
                        @Param("startDate") LocalDate startDate,
                        @Param("endDate") LocalDate endDate);
}

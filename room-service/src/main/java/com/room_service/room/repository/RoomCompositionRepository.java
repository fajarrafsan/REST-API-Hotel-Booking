package com.room_service.room.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.room_service.room.model.room_composition.RoomAreaType;
import com.room_service.room.model.room_composition.RoomComposition;

public interface RoomCompositionRepository extends JpaRepository<RoomComposition, Long> {
    boolean existsByRoom_Id(Long roomId);

    List<RoomComposition> findByRoom_IdAndDeletedFalseOrderByAreaTypeAscDisplayOrderAsc(Long roomId);

    List<RoomComposition> findByRoom_IdAndAreaTypeAndDeletedFalseOrderByDisplayOrderAsc(Long roomId,
            RoomAreaType areaType);

    int countByRoom_IdAndAreaTypeAndDeletedFalse(Long roomId, RoomAreaType areaType);

    @Query("SELECT COALESCE(MAX(rc.displayOrder), 0) FROM RoomComposition rc WHERE rc.room.id = :roomId AND rc.areaType = :areaType AND rc.deleted = false")
    int findMaxDisplayOrderByRoomIdAndAreaType(@Param("roomId") Long roomId, @Param("areaType") RoomAreaType areaType);

    // Geser +1 untuk pembuatan baru / penyisipan
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE RoomComposition rc SET rc.displayOrder = rc.displayOrder + 1 WHERE rc.room.id = :roomId AND rc.areaType = :areaType AND rc.deleted = false AND rc.displayOrder >= :fromOrder")
    void shiftDisplayOrderUp(@Param("roomId") Long roomId, @Param("areaType") RoomAreaType areaType,
            @Param("fromOrder") int fromOrder);

    // Geser -1 saat menutup celah akibat penghapusan atau pindah area
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE RoomComposition rc SET rc.displayOrder = rc.displayOrder - 1 WHERE rc.room.id = :roomId AND rc.areaType = :areaType AND rc.deleted = false AND rc.displayOrder > :fromOrder")
    void shiftDisplayOrderDown(@Param("roomId") Long roomId, @Param("areaType") RoomAreaType areaType,
            @Param("fromOrder") int fromOrder);

    // Geser +1 pada rentang tertentu saat bergerak NAIK (contoh: 3 -> 2)
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE RoomComposition rc SET rc.displayOrder = rc.displayOrder + 1 WHERE rc.room.id = :roomId AND rc.areaType = :areaType AND rc.deleted = false AND rc.displayOrder >= :startOrder AND rc.displayOrder < :endOrder")
    void shiftOrderRangeUp(@Param("roomId") Long roomId, @Param("areaType") RoomAreaType areaType,
            @Param("startOrder") int startOrder, @Param("endOrder") int endOrder);

    // Geser -1 pada rentang tertentu saat bergerak TURUN (contoh: 2 -> 3)
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE RoomComposition rc SET rc.displayOrder = rc.displayOrder - 1 WHERE rc.room.id = :roomId AND rc.areaType = :areaType AND rc.deleted = false AND rc.displayOrder > :startOrder AND rc.displayOrder <= :endOrder")
    void shiftOrderRangeDown(@Param("roomId") Long roomId, @Param("areaType") RoomAreaType areaType,
            @Param("startOrder") int startOrder, @Param("endOrder") int endOrder);
}

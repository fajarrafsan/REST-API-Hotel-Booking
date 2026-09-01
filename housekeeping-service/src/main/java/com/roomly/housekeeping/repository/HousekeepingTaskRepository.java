package com.roomly.housekeeping.repository;

import com.roomly.housekeeping.model.HousekeepingTask;
import com.roomly.housekeeping.model.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HousekeepingTaskRepository extends JpaRepository<HousekeepingTask, Long> {
    List<HousekeepingTask> findByStatusOrderByCreatedAtDesc(Status status);
    List<HousekeepingTask> findByRoomUnitIdOrderByCreatedAtDesc(Long roomUnitId);
    List<HousekeepingTask> findByRoomUnitIdAndHotelIdOrderByCreatedAtDesc(Long roomUnitId, Long hotelId);

    @Query("""
            SELECT task
            FROM HousekeepingTask task
            WHERE (:status IS NULL OR task.status = :status)
              AND (:hotelId IS NULL OR task.hotelId = :hotelId)
              AND (:assignedToUserId IS NULL OR task.assignedToUserId = :assignedToUserId)
            ORDER BY task.createdAt DESC
            """)
    List<HousekeepingTask> findAllForOperations(
            @Param("status") Status status,
            @Param("hotelId") Long hotelId,
            @Param("assignedToUserId") Long assignedToUserId);
}

package com.roomly.housekeeping.repository;

import com.roomly.housekeeping.model.HousekeepingTask;
import com.roomly.housekeeping.model.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HousekeepingTaskRepository extends JpaRepository<HousekeepingTask, Long> {
    List<HousekeepingTask> findByStatusOrderByCreatedAtDesc(Status status);
    List<HousekeepingTask> findByRoomUnitIdOrderByCreatedAtDesc(Long roomUnitId);
}

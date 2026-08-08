package com.roomly.housekeeping.service;

import com.roomly.housekeeping.dto.request.CreateHousekeepingTaskRequest;
import com.roomly.housekeeping.dto.request.UpdateHousekeepingTaskRequest;
import com.roomly.housekeeping.dto.response.HousekeepingTaskResponse;

import java.util.List;

public interface HousekeepingService {
    HousekeepingTaskResponse createTask(CreateHousekeepingTaskRequest request);
    List<HousekeepingTaskResponse> getTasksByRoomUnitId(Long roomUnitId);
    List<HousekeepingTaskResponse> getPendingTasks();
    HousekeepingTaskResponse startTask(Long taskId, Long assignedToUserId);
    HousekeepingTaskResponse completeTask(Long taskId);
    HousekeepingTaskResponse cancelTask(Long taskId);
    HousekeepingTaskResponse updateTask(Long taskId, UpdateHousekeepingTaskRequest request);
}

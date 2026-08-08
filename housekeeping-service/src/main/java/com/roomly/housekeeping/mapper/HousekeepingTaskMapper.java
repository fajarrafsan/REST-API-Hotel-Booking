package com.roomly.housekeeping.mapper;

import com.roomly.housekeeping.dto.response.HousekeepingTaskResponse;
import com.roomly.housekeeping.model.HousekeepingTask;
import org.springframework.stereotype.Component;

@Component
public class HousekeepingTaskMapper {
    public HousekeepingTaskResponse toResponse(HousekeepingTask task) {
        return HousekeepingTaskResponse.builder()
                .id(task.getId())
                .roomUnitId(task.getRoomUnitId())
                .bookingId(task.getBookingId())
                .hotelId(task.getHotelId())
                .taskType(task.getTaskType())
                .status(task.getStatus())
                .assignedToUserId(task.getAssignedToUserId())
                .notes(task.getNotes())
                .startedAt(task.getStartedAt())
                .completedAt(task.getCompletedAt())
                .createdAt(task.getCreatedAt())
                .updatedAt(task.getUpdatedAt())
                .build();
    }
}

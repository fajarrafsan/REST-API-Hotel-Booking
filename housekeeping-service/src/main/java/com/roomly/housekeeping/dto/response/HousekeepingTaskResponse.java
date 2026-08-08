package com.roomly.housekeeping.dto.response;

import com.roomly.housekeeping.model.Status;
import com.roomly.housekeeping.model.TaskType;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HousekeepingTaskResponse {
    private Long id;
    private Long roomUnitId;
    private Long bookingId;
    private Long hotelId;
    private TaskType taskType;
    private Status status;
    private Long assignedToUserId;
    private String notes;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

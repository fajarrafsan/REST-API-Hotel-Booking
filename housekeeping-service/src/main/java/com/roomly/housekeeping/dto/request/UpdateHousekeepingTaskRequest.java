package com.roomly.housekeeping.dto.request;

import com.roomly.housekeeping.model.Status;
import com.roomly.housekeeping.model.TaskType;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateHousekeepingTaskRequest {
    private Long assignedToUserId;
    private Status status;
    private TaskType taskType;

    @Size(max = 1000)
    private String notes;
}

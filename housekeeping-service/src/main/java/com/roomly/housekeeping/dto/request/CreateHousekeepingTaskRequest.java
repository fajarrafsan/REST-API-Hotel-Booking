package com.roomly.housekeeping.dto.request;

import com.roomly.housekeeping.model.TaskType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateHousekeepingTaskRequest {
    @NotNull(message = "Room Unit ID cannot be null")
    private Long roomUnitId;
    
    private Long bookingId;
    private Long hotelId;
    private Long assignedToUserId;
    private TaskType taskType;

    @Size(max = 1000)
    private String notes;
}

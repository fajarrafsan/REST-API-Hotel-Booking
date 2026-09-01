package com.roomly.housekeeping.controller.internal;

import com.roomly.housekeeping.dto.request.CreateHousekeepingTaskRequest;
import com.roomly.housekeeping.dto.response.HousekeepingTaskResponse;
import com.roomly.housekeeping.service.HousekeepingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/internal/housekeeping")
@RequiredArgsConstructor
public class HousekeepingInternalController {

    private final HousekeepingService housekeepingService;

    @PostMapping("/tasks")
    public HousekeepingTaskResponse createAutoTask(@RequestBody CreateHousekeepingTaskRequest request) {
        log.info("[HousekeepingInternalController] Internal REST request to automatically create housekeeping task for room unit ID: {}", request.getRoomUnitId());
        HousekeepingTaskResponse response = housekeepingService.createInternalTask(request);
        log.info("[HousekeepingInternalController] Automatically created housekeeping task ID: {}", response.getId());
        return response;
    }
}

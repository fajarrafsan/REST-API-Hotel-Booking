package com.roomly.housekeeping.controller;

import com.common.exception.ApiErrorResponse;
import com.roomly.housekeeping.dto.request.CreateHousekeepingTaskRequest;
import com.roomly.housekeeping.dto.request.UpdateHousekeepingTaskRequest;
import com.roomly.housekeeping.dto.response.HousekeepingTaskResponse;
import com.roomly.housekeeping.model.Status;
import com.roomly.housekeeping.service.HousekeepingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/admin/housekeeping")
@RequiredArgsConstructor
public class HousekeepingController {

    private final HousekeepingService housekeepingService;

    @GetMapping("/tasks")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'HOUSEKEEPING', 'MAINTENANCE')")
    public ResponseEntity<List<HousekeepingTaskResponse>> getTasks(
            @RequestParam(required = false) Status status,
            @RequestParam(required = false) Long hotelId,
            @RequestParam(required = false) Long assignedToUserId
    ) {
        log.info(
                "[HousekeepingController] Listing tasks. Status: {}, hotel ID: {}, assigned user ID: {}",
                status, hotelId, assignedToUserId);
        return ResponseEntity.ok(housekeepingService.getTasks(status, hotelId, assignedToUserId));
    }

    @PostMapping("/tasks")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public ResponseEntity<HousekeepingTaskResponse> createTask(
            @Valid @RequestBody CreateHousekeepingTaskRequest request
    ) {
        log.info("[HousekeepingController] REST request to create housekeeping task for room unit ID: {}", request.getRoomUnitId());
        HousekeepingTaskResponse response = housekeepingService.createTask(request);
        log.info("[HousekeepingController] Successfully created housekeeping task ID: {}", response.getId());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/room-units/{roomUnitId}/tasks")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'HOUSEKEEPING', 'MAINTENANCE')")
    public ResponseEntity<List<HousekeepingTaskResponse>> getTasksByRoomUnitId(
            @PathVariable Long roomUnitId
    ) {
        log.info("[HousekeepingController] REST request to fetch tasks for room unit ID: {}", roomUnitId);
        List<HousekeepingTaskResponse> response = housekeepingService.getTasksByRoomUnitId(roomUnitId);
        log.info("[HousekeepingController] Successfully retrieved {} tasks for room unit ID: {}", response.size(), roomUnitId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/tasks/pending")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'HOUSEKEEPING', 'MAINTENANCE')")
    public ResponseEntity<List<HousekeepingTaskResponse>> getPendingTasks() {
        log.info("[HousekeepingController] REST request to fetch all pending housekeeping tasks");
        List<HousekeepingTaskResponse> response = housekeepingService.getPendingTasks();
        log.info("[HousekeepingController] Successfully retrieved {} pending housekeeping tasks", response.size());
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/tasks/{taskId}/start")
    @PreAuthorize("hasAnyRole('ADMIN', 'HOUSEKEEPING', 'MAINTENANCE')")
    public ResponseEntity<HousekeepingTaskResponse> startTask(
            @PathVariable Long taskId,
            @RequestParam(required = false) Long assignedToUserId
    ) {
        log.info("[HousekeepingController] REST request to start housekeeping task ID: {}, assigned user ID: {}", taskId, assignedToUserId);
        HousekeepingTaskResponse response = housekeepingService.startTask(taskId, assignedToUserId);
        log.info("[HousekeepingController] Successfully started housekeeping task ID: {}", taskId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/tasks/{taskId}/complete")
    @PreAuthorize("hasAnyRole('ADMIN', 'HOUSEKEEPING', 'MAINTENANCE')")
    public ResponseEntity<HousekeepingTaskResponse> completeTask(
            @PathVariable Long taskId
    ) {
        log.info("[HousekeepingController] REST request to complete housekeeping task ID: {}", taskId);
        HousekeepingTaskResponse response = housekeepingService.completeTask(taskId);
        log.info("[HousekeepingController] Successfully completed housekeeping task ID: {}", taskId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/tasks/{taskId}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public ResponseEntity<HousekeepingTaskResponse> cancelTask(
            @PathVariable Long taskId
    ) {
        log.info("[HousekeepingController] REST request to cancel housekeeping task ID: {}", taskId);
        HousekeepingTaskResponse response = housekeepingService.cancelTask(taskId);
        log.info("[HousekeepingController] Successfully cancelled housekeeping task ID: {}", taskId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/tasks/{taskId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public ResponseEntity<HousekeepingTaskResponse> updateTask(
            @PathVariable Long taskId,
            @RequestBody UpdateHousekeepingTaskRequest request
    ) {
        log.info("[HousekeepingController] REST request to update housekeeping task ID: {}", taskId);
        HousekeepingTaskResponse response = housekeepingService.updateTask(taskId, request);
        log.info("[HousekeepingController] Successfully updated housekeeping task ID: {}", taskId);
        return ResponseEntity.ok(response);
    }
}

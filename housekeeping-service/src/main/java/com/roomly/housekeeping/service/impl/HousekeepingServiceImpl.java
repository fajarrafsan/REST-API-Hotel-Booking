package com.roomly.housekeeping.service.impl;

import com.common.messaging.EventType;
import com.roomly.housekeeping.client.RoomInternalClient;
import com.roomly.housekeeping.event.HousekeepingEventPublisher;
import com.roomly.housekeeping.dto.request.CreateHousekeepingTaskRequest;
import com.roomly.housekeeping.dto.request.UpdateHousekeepingTaskRequest;
import com.roomly.housekeeping.dto.response.HousekeepingTaskResponse;
import com.roomly.housekeeping.exception.BadRequestException;
import com.roomly.housekeeping.exception.ResourceNotFoundException;
import com.roomly.housekeeping.mapper.HousekeepingTaskMapper;
import com.roomly.housekeeping.model.HousekeepingTask;
import com.roomly.housekeeping.model.Status;
import com.roomly.housekeeping.model.TaskType;
import com.roomly.housekeeping.repository.HousekeepingTaskRepository;
import com.roomly.housekeeping.service.HousekeepingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class HousekeepingServiceImpl implements HousekeepingService {

    private final HousekeepingTaskRepository housekeepingTaskRepository;
    private final HousekeepingTaskMapper housekeepingTaskMapper;
    private final RoomInternalClient roomInternalClient;
    private final HousekeepingEventPublisher housekeepingEventPublisher;

    @Override
    @Transactional
    public HousekeepingTaskResponse createTask(CreateHousekeepingTaskRequest request) {
        log.info("[HousekeepingService] Creating task for room unit ID: {}", request.getRoomUnitId());

        HousekeepingTask task = HousekeepingTask.builder()
                .roomUnitId(request.getRoomUnitId())
                .bookingId(request.getBookingId())
                .hotelId(request.getHotelId())
                .taskType(request.getTaskType() != null ? request.getTaskType() : TaskType.CLEANING)
                .status(Status.PENDING)
                .assignedToUserId(request.getAssignedToUserId())
                .notes(request.getNotes())
                .build();

        HousekeepingTask saved = housekeepingTaskRepository.save(task);
        housekeepingEventPublisher.publish(EventType.HOUSEKEEPING_TASK_CREATED, saved);
        return housekeepingTaskMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<HousekeepingTaskResponse> getTasksByRoomUnitId(Long roomUnitId) {
        return housekeepingTaskRepository.findByRoomUnitIdOrderByCreatedAtDesc(roomUnitId)
                .stream()
                .map(housekeepingTaskMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HousekeepingTaskResponse> getPendingTasks() {
        return housekeepingTaskRepository.findByStatusOrderByCreatedAtDesc(Status.PENDING)
                .stream()
                .map(housekeepingTaskMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public HousekeepingTaskResponse startTask(Long taskId, Long assignedToUserId) {
        log.info("[HousekeepingService] Starting task ID: {}", taskId);
        HousekeepingTask task = getTaskOrThrow(taskId);

        if (task.getStatus() != Status.PENDING) {
            throw new BadRequestException("Only pending tasks can be started");
        }

        task.setStatus(Status.IN_PROGRESS);
        task.setStartedAt(LocalDateTime.now());
        if (assignedToUserId != null) {
            task.setAssignedToUserId(assignedToUserId);
        }

        HousekeepingTask saved = housekeepingTaskRepository.save(task);

        try {
            roomInternalClient.updateUnitStatus(task.getRoomUnitId(), "CLEANING");
            log.info("[HousekeepingService] Successfully requested RoomUnit status change to CLEANING for unit ID: {}", task.getRoomUnitId());
        } catch (Exception e) {
            log.error("[HousekeepingService] Failed to update RoomUnit status to CLEANING for unit ID: {}. Error: {}", task.getRoomUnitId(), e.getMessage());
            throw new BadRequestException("Failed to update room unit status in room-service: " + e.getMessage());
        }

        housekeepingEventPublisher.publish(EventType.HOUSEKEEPING_TASK_STARTED, saved);
        return housekeepingTaskMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public HousekeepingTaskResponse completeTask(Long taskId) {
        log.info("[HousekeepingService] Completing task ID: {}", taskId);
        HousekeepingTask task = getTaskOrThrow(taskId);

        if (task.getStatus() != Status.IN_PROGRESS) {
            throw new BadRequestException("Only in-progress tasks can be completed");
        }

        task.setStatus(Status.DONE);
        task.setCompletedAt(LocalDateTime.now());

        HousekeepingTask saved = housekeepingTaskRepository.save(task);

        try {
            roomInternalClient.updateUnitStatus(task.getRoomUnitId(), "AVAILABLE");
            log.info("[HousekeepingService] Successfully requested RoomUnit status change to AVAILABLE for unit ID: {}", task.getRoomUnitId());
        } catch (Exception e) {
            log.error("[HousekeepingService] Failed to update RoomUnit status to AVAILABLE for unit ID: {}. Error: {}", task.getRoomUnitId(), e.getMessage());
            throw new BadRequestException("Failed to update room unit status in room-service: " + e.getMessage());
        }

        housekeepingEventPublisher.publish(EventType.HOUSEKEEPING_TASK_COMPLETED, saved);
        return housekeepingTaskMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public HousekeepingTaskResponse cancelTask(Long taskId) {
        log.info("[HousekeepingService] Cancelling task ID: {}", taskId);
        HousekeepingTask task = getTaskOrThrow(taskId);

        if (task.getStatus() == Status.DONE) {
            throw new BadRequestException("Done tasks cannot be cancelled");
        }

        task.setStatus(Status.CANCELLED);
        HousekeepingTask saved = housekeepingTaskRepository.save(task);
        return housekeepingTaskMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public HousekeepingTaskResponse updateTask(Long taskId, UpdateHousekeepingTaskRequest request) {
        log.info("[HousekeepingService] Updating task ID: {}", taskId);
        HousekeepingTask task = getTaskOrThrow(taskId);

        if (request.getAssignedToUserId() != null) {
            task.setAssignedToUserId(request.getAssignedToUserId());
        }

        if (request.getTaskType() != null) {
            task.setTaskType(request.getTaskType());
        }

        if (request.getStatus() != null) {
            task.setStatus(request.getStatus());
        }

        if (request.getNotes() != null) {
            task.setNotes(request.getNotes());
        }

        HousekeepingTask saved = housekeepingTaskRepository.save(task);
        return housekeepingTaskMapper.toResponse(saved);
    }

    private HousekeepingTask getTaskOrThrow(Long taskId) {
        return housekeepingTaskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Housekeeping task not found with id: " + taskId));
    }
}

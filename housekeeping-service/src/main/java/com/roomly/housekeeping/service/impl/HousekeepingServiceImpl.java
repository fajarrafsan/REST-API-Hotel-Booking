package com.roomly.housekeeping.service.impl;

import com.common.messaging.EventType;
import com.common.security.jwt.UserPrincipal;
import com.roomly.housekeeping.client.AuthInternalClient;
import com.roomly.housekeeping.client.RoomInternalClient;
import com.roomly.housekeeping.client.dto.InternalUserResponse;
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
import com.roomly.housekeeping.security.HousekeepingAccessGuard;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import feign.FeignException;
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
    private final AuthInternalClient authInternalClient;
    private final HousekeepingEventPublisher housekeepingEventPublisher;
    private final HousekeepingAccessGuard accessGuard;

    @Override
    @Transactional
    public HousekeepingTaskResponse createTask(CreateHousekeepingTaskRequest request) {
        UserPrincipal actor = accessGuard.requireOperationalActor();
        Long unitHotelId = roomInternalClient.getUnitHotelId(request.getRoomUnitId());
        Long scopedHotelId = accessGuard.resolveHotelScope(request.getHotelId(), actor);
        if (accessGuard.isAdmin(actor) && scopedHotelId == null) {
            scopedHotelId = unitHotelId;
        }
        validateRoomUnitHotel(request.getRoomUnitId(), unitHotelId, scopedHotelId);
        return persistNewTask(request, scopedHotelId);
    }

    @Override
    @Transactional
    public HousekeepingTaskResponse createInternalTask(CreateHousekeepingTaskRequest request) {
        Long unitHotelId = roomInternalClient.getUnitHotelId(request.getRoomUnitId());
        validateRoomUnitHotel(request.getRoomUnitId(), unitHotelId, request.getHotelId());
        return persistNewTask(request, request.getHotelId());
    }

    private HousekeepingTaskResponse persistNewTask(CreateHousekeepingTaskRequest request, Long hotelId) {
        log.info("[HousekeepingService] Creating task for room unit ID: {} in hotel ID: {}",
                request.getRoomUnitId(), hotelId);

        validateAssigneeForHotel(request.getAssignedToUserId(), hotelId);

        HousekeepingTask task = HousekeepingTask.builder()
                .roomUnitId(request.getRoomUnitId())
                .bookingId(request.getBookingId())
                .hotelId(hotelId)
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
    public List<HousekeepingTaskResponse> getTasks(Status status, Long hotelId, Long assignedToUserId) {
        UserPrincipal actor = accessGuard.requireOperationalActor();
        Long scopedHotelId = accessGuard.resolveHotelScope(hotelId, actor);
        return housekeepingTaskRepository.findAllForOperations(status, scopedHotelId, assignedToUserId)
                .stream()
                .map(housekeepingTaskMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HousekeepingTaskResponse> getTasksByRoomUnitId(Long roomUnitId) {
        UserPrincipal actor = accessGuard.requireOperationalActor();
        Long unitHotelId = roomInternalClient.getUnitHotelId(roomUnitId);
        Long scopedHotelId = accessGuard.resolveHotelScope(unitHotelId, actor);
        List<HousekeepingTask> tasks = accessGuard.isAdmin(actor)
                ? housekeepingTaskRepository.findByRoomUnitIdOrderByCreatedAtDesc(roomUnitId)
                : housekeepingTaskRepository.findByRoomUnitIdAndHotelIdOrderByCreatedAtDesc(
                        roomUnitId, scopedHotelId);
        return tasks
                .stream()
                .map(housekeepingTaskMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HousekeepingTaskResponse> getPendingTasks() {
        UserPrincipal actor = accessGuard.requireOperationalActor();
        Long scopedHotelId = accessGuard.resolveHotelScope(null, actor);
        return housekeepingTaskRepository.findAllForOperations(Status.PENDING, scopedHotelId, null)
                .stream()
                .map(housekeepingTaskMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public HousekeepingTaskResponse startTask(Long taskId, Long assignedToUserId) {
        log.info("[HousekeepingService] Starting task ID: {}", taskId);
        HousekeepingTask task = getTaskOrThrow(taskId);
        UserPrincipal actor = accessGuard.requireOperationalActor();
        Long resolvedAssignee = accessGuard.resolveStartAssignee(task, assignedToUserId, actor);
        validateRoomUnitHotel(task.getRoomUnitId(), roomInternalClient.getUnitHotelId(task.getRoomUnitId()),
                task.getHotelId());

        if (task.getStatus() != Status.PENDING) {
            throw new BadRequestException("Only pending tasks can be started");
        }

        validateAssigneeForHotel(resolvedAssignee, task.getHotelId());

        task.setStatus(Status.IN_PROGRESS);
        task.setStartedAt(LocalDateTime.now());
        task.setAssignedToUserId(resolvedAssignee);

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
        UserPrincipal actor = accessGuard.requireOperationalActor();
        accessGuard.validateCompletionAssignee(task, actor);
        validateRoomUnitHotel(task.getRoomUnitId(), roomInternalClient.getUnitHotelId(task.getRoomUnitId()),
                task.getHotelId());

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
        accessGuard.validateTaskScope(task, accessGuard.requireOperationalActor());

        if (task.getStatus() != Status.PENDING) {
            throw new BadRequestException("Only pending tasks can be cancelled");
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
        accessGuard.validateTaskScope(task, accessGuard.requireOperationalActor());

        if (request.getStatus() != null) {
            throw new BadRequestException("Task status must be changed through start, complete, or cancel actions");
        }

        if (request.getAssignedToUserId() != null) {
            validateAssigneeForHotel(request.getAssignedToUserId(), task.getHotelId());
            task.setAssignedToUserId(request.getAssignedToUserId());
        }

        if (request.getTaskType() != null) {
            task.setTaskType(request.getTaskType());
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

    private void validateRoomUnitHotel(Long roomUnitId, Long actualHotelId, Long expectedHotelId) {
        if (expectedHotelId == null) {
            throw new BadRequestException("hotelId is required for a housekeeping task");
        }
        if (actualHotelId == null || !expectedHotelId.equals(actualHotelId)) {
            log.warn("[HousekeepingService] Room unit {} belongs to hotel {}, not requested hotel {}",
                    roomUnitId, actualHotelId, expectedHotelId);
            throw new BadRequestException("Room unit does not belong to the task's hotel");
        }
    }

    private void validateAssigneeForHotel(Long assigneeUserId, Long taskHotelId) {
        if (assigneeUserId == null) {
            return;
        }

        InternalUserResponse assignee;
        try {
            assignee = authInternalClient.getUserById(assigneeUserId);
        } catch (FeignException.NotFound ex) {
            throw new BadRequestException("Assigned staff user was not found");
        } catch (Exception ex) {
            log.error("[HousekeepingService] Failed to verify assignee {}: {}", assigneeUserId, ex.getMessage());
            throw new BadRequestException("Unable to verify the assigned staff user right now");
        }

        if (assignee == null || !assigneeUserId.equals(assignee.getId())) {
            throw new BadRequestException("Assigned staff user was not found");
        }
        if (!"ACTIVE".equalsIgnoreCase(assignee.getStatus())) {
            throw new BadRequestException("Assigned staff user is not active");
        }
        if (!"HOUSEKEEPING".equalsIgnoreCase(assignee.getRole())
                && !"MAINTENANCE".equalsIgnoreCase(assignee.getRole())) {
            throw new BadRequestException("Tasks can only be assigned to housekeeping or maintenance staff");
        }
        if (taskHotelId == null || !taskHotelId.equals(assignee.getHotelId())) {
            log.warn("[HousekeepingService] Assignee {} belongs to hotel {}, not task hotel {}",
                    assigneeUserId, assignee.getHotelId(), taskHotelId);
            throw new BadRequestException("Assigned staff user does not belong to the task's hotel");
        }
    }
}

package com.roomly.housekeeping.event;

import java.util.HashMap;
import java.util.Map;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.common.messaging.DomainEvent;
import com.common.messaging.EventType;
import com.common.messaging.ReferenceType;
import com.roomly.housekeeping.model.HousekeepingTask;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Housekeeping notifications go to staff, so events carry a hotel id and a role
 * instead of a single recipient user.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HousekeepingEventPublisher {

    private static final String SOURCE = "housekeeping-service";
    private static final String HOUSEKEEPING_ROLE = "HOUSEKEEPING";
    private static final String FRONT_DESK_ROLES = "RECEPTIONIST,ADMIN";

    private final ApplicationEventPublisher applicationEventPublisher;

    public void publish(EventType eventType, HousekeepingTask task) {
        DomainEvent event = DomainEvent.of(eventType, ReferenceType.HOUSEKEEPING, task.getId())
                .source(SOURCE)
                .recipientHotelId(task.getHotelId())
                .recipientRole(resolveAudience(eventType))
                .recipientUserId(eventType == EventType.HOUSEKEEPING_TASK_CREATED ? task.getAssignedToUserId() : null)
                .data(toData(task))
                .build();

        log.debug("[HousekeepingEventPublisher] Queued {} for task {}", eventType, task.getId());
        applicationEventPublisher.publishEvent(event);
    }

    /**
     * A new task concerns the cleaners; progress updates concern the front desk
     * waiting for the unit.
     */
    private String resolveAudience(EventType eventType) {
        return eventType == EventType.HOUSEKEEPING_TASK_CREATED ? HOUSEKEEPING_ROLE : FRONT_DESK_ROLES;
    }

    private Map<String, Object> toData(HousekeepingTask task) {
        Map<String, Object> data = new HashMap<>();
        data.put("taskId", task.getId());
        data.put("roomUnitId", task.getRoomUnitId());
        data.put("bookingId", task.getBookingId());
        data.put("hotelId", task.getHotelId());
        data.put("taskType", task.getTaskType());
        data.put("status", task.getStatus());
        data.put("notes", task.getNotes());
        return data;
    }
}

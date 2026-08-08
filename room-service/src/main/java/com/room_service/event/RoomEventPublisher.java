package com.room_service.event;

import java.util.HashMap;
import java.util.Map;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.common.messaging.DomainEvent;
import com.common.messaging.EventType;
import com.common.messaging.ReferenceType;
import com.room_service.room.model.roomUnit.RoomUnit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Events are handed to Spring rather than the broker directly, so the shared
 * {@code DomainEventPublisher} can hold them until the surrounding transaction
 * commits.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RoomEventPublisher {

    private static final String SOURCE = "room-service";
    private static final String FRONT_DESK_ROLES = "RECEPTIONIST,ADMIN";

    private final ApplicationEventPublisher applicationEventPublisher;

    public void publishRoomReady(RoomUnit unit) {
        Map<String, Object> data = new HashMap<>();
        data.put("roomUnitId", unit.getId());
        data.put("roomNumber", unit.getRoomNumber());
        data.put("roomId", unit.getRoom().getId());
        data.put("roomName", unit.getRoom().getRoomName());
        data.put("hotelId", unit.getRoom().getHotelId());

        DomainEvent event = DomainEvent.of(EventType.ROOM_READY, ReferenceType.ROOM, unit.getId())
                .source(SOURCE)
                .recipientHotelId(unit.getRoom().getHotelId())
                .recipientRole(FRONT_DESK_ROLES)
                .data(data)
                .build();

        log.debug("[RoomEventPublisher] Queued ROOM_READY for room unit {}", unit.getId());
        applicationEventPublisher.publishEvent(event);
    }
}

package com.common.messaging;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Envelope for every event published to {@code roomly.events}. The payload only
 * carries identifiers plus the variables a notification template needs, never
 * sensitive data, because messages linger in the broker.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DomainEvent {

    private String eventId;

    private EventType eventType;

    private LocalDateTime occurredAt;

    private String source;

    private ReferenceType referenceType;

    private Long referenceId;

    private Long recipientUserId;

    private Long recipientHotelId;

    private String recipientRole;

    @Builder.Default
    private Map<String, Object> data = new HashMap<>();

    public static DomainEventBuilder of(EventType eventType, ReferenceType referenceType, Long referenceId) {
        return DomainEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .occurredAt(LocalDateTime.now())
                .eventType(eventType)
                .referenceType(referenceType)
                .referenceId(referenceId);
    }

    public Object get(String key) {
        return data == null ? null : data.get(key);
    }

    public String getString(String key) {
        Object value = get(key);
        return value == null ? null : String.valueOf(value);
    }
}

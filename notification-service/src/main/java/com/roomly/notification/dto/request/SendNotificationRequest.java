package com.roomly.notification.dto.request;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.common.messaging.EventType;
import com.common.messaging.ReferenceType;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SendNotificationRequest {

    @NotEmpty(message = "userIds is required")
    private List<Long> userIds;

    @NotNull(message = "eventType is required")
    private EventType eventType;

    private ReferenceType referenceType;

    private Long referenceId;

    /** Overrides the stored template when provided. */
    private String title;

    private String message;

    private Map<String, Object> data = new HashMap<>();
}

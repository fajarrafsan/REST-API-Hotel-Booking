package com.roomly.notification.dto.request;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.common.messaging.EventType;
import com.common.messaging.ReferenceType;
import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
    @Size(max = 200, message = "title must not exceed 200 characters")
    private String title;

    @Size(max = 8000, message = "message must not exceed 8000 characters")
    private String message;

    private Map<String, Object> data = new HashMap<>();

    @JsonIgnore
    @AssertTrue(message = "title and message must both be provided, or both be omitted")
    public boolean isManualOverrideValid() {
        if (title == null && message == null) {
            return true;
        }
        return title != null && !title.isBlank()
                && message != null && !message.isBlank();
    }
}

package com.roomly.notification.dto.request;

import com.common.messaging.EventType;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateNotificationPreferenceRequest {

    @NotNull(message = "eventType is required")
    private EventType eventType;

    @NotNull(message = "inAppEnabled is required")
    private Boolean inAppEnabled;

    @NotNull(message = "emailEnabled is required")
    private Boolean emailEnabled;
}

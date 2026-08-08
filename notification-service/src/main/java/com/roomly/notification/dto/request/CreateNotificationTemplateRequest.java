package com.roomly.notification.dto.request;

import com.common.messaging.EventType;
import com.roomly.notification.model.NotificationChannel;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateNotificationTemplateRequest {

    @NotNull(message = "eventType is required")
    private EventType eventType;

    @NotNull(message = "channel is required")
    private NotificationChannel channel;

    @NotBlank(message = "titleTemplate is required")
    @Size(max = 200, message = "titleTemplate must not exceed 200 characters")
    private String titleTemplate;

    @NotBlank(message = "messageTemplate is required")
    @Size(max = 4000, message = "messageTemplate must not exceed 4000 characters")
    private String messageTemplate;

    private Boolean isActive = true;
}

package com.roomly.notification.dto.response;

import java.time.LocalDateTime;

import com.common.messaging.EventType;
import com.roomly.notification.model.NotificationChannel;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class NotificationTemplateResponse {

    private Long id;
    private EventType eventType;
    private NotificationChannel channel;
    private String titleTemplate;
    private String messageTemplate;
    private Boolean isActive;
    private LocalDateTime updatedAt;
}

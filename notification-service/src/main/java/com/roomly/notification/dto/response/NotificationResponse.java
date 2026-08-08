package com.roomly.notification.dto.response;

import java.time.LocalDateTime;

import com.common.messaging.EventType;
import com.common.messaging.ReferenceType;
import com.roomly.notification.model.DeliveryStatus;
import com.roomly.notification.model.NotificationChannel;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class NotificationResponse {

    private Long id;
    private Long userId;
    private EventType notificationType;
    private String title;
    private String message;
    private NotificationChannel channel;
    private ReferenceType referenceType;
    private Long referenceId;
    private Boolean isRead;
    private LocalDateTime readAt;
    private LocalDateTime sentAt;
    private DeliveryStatus deliveryStatus;
    private Integer attemptCount;
    private String failureReason;
    private LocalDateTime createdAt;
}

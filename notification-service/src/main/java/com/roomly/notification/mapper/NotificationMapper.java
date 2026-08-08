package com.roomly.notification.mapper;

import org.springframework.stereotype.Component;

import com.roomly.notification.dto.response.NotificationPreferenceResponse;
import com.roomly.notification.dto.response.NotificationResponse;
import com.roomly.notification.dto.response.NotificationTemplateResponse;
import com.roomly.notification.model.Notification;
import com.roomly.notification.model.NotificationPreference;
import com.roomly.notification.model.NotificationTemplate;

@Component
public class NotificationMapper {

    public NotificationResponse toResponse(Notification notification) {
        return NotificationResponse.builder()
                .id(notification.getId())
                .userId(notification.getUserId())
                .notificationType(notification.getNotificationType())
                .title(notification.getTitle())
                .message(notification.getMessage())
                .channel(notification.getChannel())
                .referenceType(notification.getReferenceType())
                .referenceId(notification.getReferenceId())
                .isRead(notification.getIsRead())
                .readAt(notification.getReadAt())
                .sentAt(notification.getSentAt())
                .deliveryStatus(notification.getDeliveryStatus())
                .attemptCount(notification.getAttemptCount())
                .failureReason(notification.getFailureReason())
                .createdAt(notification.getCreatedAt())
                .build();
    }

    public NotificationPreferenceResponse toResponse(NotificationPreference preference) {
        return NotificationPreferenceResponse.builder()
                .id(preference.getId())
                .userId(preference.getUserId())
                .eventType(preference.getEventType())
                .inAppEnabled(preference.getInAppEnabled())
                .emailEnabled(preference.getEmailEnabled())
                .build();
    }

    public NotificationTemplateResponse toResponse(NotificationTemplate template) {
        return NotificationTemplateResponse.builder()
                .id(template.getId())
                .eventType(template.getEventType())
                .channel(template.getChannel())
                .titleTemplate(template.getTitleTemplate())
                .messageTemplate(template.getMessageTemplate())
                .isActive(template.getIsActive())
                .updatedAt(template.getUpdatedAt())
                .build();
    }
}

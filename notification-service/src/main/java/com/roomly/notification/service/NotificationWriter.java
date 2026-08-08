package com.roomly.notification.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.common.messaging.DomainEvent;
import com.roomly.notification.model.DeliveryStatus;
import com.roomly.notification.model.Notification;
import com.roomly.notification.model.NotificationChannel;
import com.roomly.notification.repository.NotificationRepository;
import com.roomly.notification.service.TemplateRenderer.RenderedMessage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Separate bean so each row really commits in its own transaction: one
 * duplicate or bad recipient must not discard notifications already produced
 * for the same event.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationWriter {

    private final NotificationRepository notificationRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Notification persist(DomainEvent event, Recipient recipient, NotificationChannel channel,
            RenderedMessage rendered, DeliveryStatus status) {
        if (event.getEventId() != null && notificationRepository
                .existsByEventIdAndChannelAndUserId(event.getEventId(), channel, recipient.getUserId())) {
            log.info("[NotificationWriter] Skipping duplicate {} {} for user {}",
                    channel, event.getEventId(), recipient.getUserId());
            return null;
        }

        Notification notification = Notification.builder()
                .eventId(event.getEventId())
                .userId(recipient.getUserId())
                .notificationType(event.getEventType())
                .title(rendered.title())
                .message(rendered.message())
                .channel(channel)
                .referenceType(event.getReferenceType())
                .referenceId(event.getReferenceId())
                .isRead(false)
                .deliveryStatus(status)
                .sentAt(status == DeliveryStatus.SENT ? LocalDateTime.now() : null)
                .build();

        Notification saved = notificationRepository.save(notification);
        log.info("[NotificationWriter] Stored {} notification {} for user {} ({})",
                channel, saved.getId(), recipient.getUserId(), event.getEventType());
        return saved;
    }
}

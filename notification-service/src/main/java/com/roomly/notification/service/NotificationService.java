package com.roomly.notification.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.common.messaging.DomainEvent;
import com.common.messaging.EventType;
import com.roomly.notification.dto.request.SendNotificationRequest;
import com.roomly.notification.dto.response.NotificationResponse;
import com.roomly.notification.exception.BadRequestException;
import com.roomly.notification.exception.ResourceNotFoundException;
import com.roomly.notification.mapper.NotificationMapper;
import com.roomly.notification.model.DeliveryStatus;
import com.roomly.notification.model.Notification;
import com.roomly.notification.model.NotificationChannel;
import com.roomly.notification.repository.NotificationRepository;
import com.roomly.notification.service.TemplateRenderer.RenderedMessage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationMapper notificationMapper;
    private final NotificationDispatcher notificationDispatcher;

    @Transactional(readOnly = true)
    public Page<NotificationResponse> list(Long userId, EventType type, Pageable pageable) {
        Page<Notification> notifications = type == null
                ? notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable)
                : notificationRepository.findByUserIdAndNotificationTypeOrderByCreatedAtDesc(userId, type, pageable);
        return notifications.map(notificationMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public NotificationResponse getById(Long userId, Long notificationId) {
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Notification not found with id: " + notificationId));
        return notificationMapper.toResponse(notification);
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> listUnread(Long userId, Pageable pageable) {
        return notificationRepository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(userId, pageable)
                .map(notificationMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public long countUnread(Long userId) {
        return notificationRepository.countByUserIdAndIsReadFalse(userId);
    }

    @Transactional
    public NotificationResponse markAsRead(Long userId, Long notificationId) {
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Notification not found with id: " + notificationId));

        if (!Boolean.TRUE.equals(notification.getIsRead())) {
            notification.setIsRead(true);
            notification.setReadAt(LocalDateTime.now());
            notification.setDeliveryStatus(DeliveryStatus.READ);
            notification = notificationRepository.save(notification);
        }
        return notificationMapper.toResponse(notification);
    }

    @Transactional
    public long markAllAsRead(Long userId) {
        int updated = notificationRepository.markAllAsRead(userId);
        log.info("[NotificationService] Marked {} notification(s) as read for user {}", updated, userId);
        return updated;
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> search(Long userId, EventType type, NotificationChannel channel,
            Pageable pageable) {
        return notificationRepository.search(userId, type, channel, pageable)
                .map(notificationMapper::toResponse);
    }

    /**
     * Manual broadcast from the admin console. It reuses the same dispatcher as
     * the event listener so preferences, templates, and delivery logs behave
     * identically.
     */
    public int sendManual(SendNotificationRequest request) {
        DomainEvent event = DomainEvent.of(
                request.getEventType(),
                request.getReferenceType(),
                request.getReferenceId())
                .data(request.getData())
                .source("admin")
                .build();

        RenderedMessage override = resolveManualOverride(request.getTitle(), request.getMessage());

        List<Long> userIds = request.getUserIds();
        for (Long userId : userIds) {
            event.setRecipientUserId(userId);
            notificationDispatcher.dispatch(event, override);
        }
        log.info("[NotificationService] Admin dispatched {} to {} user(s)", request.getEventType(), userIds.size());
        return userIds.size();
    }

    /**
     * Resolves an optional manual wording override consistently for admin and
     * internal entry points. Service-level validation protects callers that do
     * not pass through Jakarta Bean Validation.
     */
    public RenderedMessage resolveManualOverride(String title, String message) {
        if (title == null && message == null) {
            return null;
        }
        if (title == null || message == null || title.isBlank() || message.isBlank()) {
            throw new BadRequestException("title and message must both be provided, or both be omitted");
        }
        return new RenderedMessage(title, message);
    }
}

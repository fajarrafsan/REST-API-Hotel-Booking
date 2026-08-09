package com.roomly.notification.scheduler;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.roomly.notification.client.AuthInternalClient;
import com.roomly.notification.client.dto.InternalUserResponse;
import com.roomly.notification.config.NotificationProperties;
import com.roomly.notification.model.DeliveryStatus;
import com.roomly.notification.model.Notification;
import com.roomly.notification.model.NotificationChannel;
import com.roomly.notification.repository.NotificationRepository;
import com.roomly.notification.service.EmailService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Retries EMAIL notifications left in {@link DeliveryStatus#RETRYING} or stuck
 * {@link DeliveryStatus#PENDING} after the configured delay.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationRetryScheduler {

    private final NotificationRepository notificationRepository;
    private final NotificationProperties properties;
    private final EmailService emailService;
    private final AuthInternalClient authInternalClient;

    /**
     * No class/method-level read-only transaction here: {@link EmailService#deliver}
     * must open its own writable transaction to update notifications and insert
     * delivery logs. A read-only outer TX would join via REQUIRED and fail inserts.
     */
    @Scheduled(fixedDelayString = "${notification.retry.delay-seconds:60}000")
    public void retryFailedEmails() {
        int maxAttempts = properties.getRetry().getMaxAttempts();
        LocalDateTime cutoff = LocalDateTime.now().minusSeconds(properties.getRetry().getDelaySeconds());

        List<Notification> candidates = notificationRepository.findEmailRetryCandidates(
                NotificationChannel.EMAIL,
                List.of(DeliveryStatus.RETRYING, DeliveryStatus.PENDING),
                maxAttempts,
                cutoff,
                PageRequest.of(0, 50));

        if (candidates.isEmpty()) {
            return;
        }

        log.info("[NotificationRetry] Retrying {} email notification(s)", candidates.size());
        for (Notification notification : candidates) {
            String email = resolveEmail(notification.getUserId());
            // deliver(null) marks FAILED with a clear reason instead of leaving RETRYING forever.
            emailService.deliver(notification.getId(), email, notification.getTitle(), notification.getMessage());
        }
    }

    private String resolveEmail(Long userId) {
        try {
            InternalUserResponse user = authInternalClient.getById(userId);
            return user != null ? user.getEmail() : null;
        } catch (Exception ex) {
            log.warn("[NotificationRetry] Auth lookup failed for user {}: {}", userId, ex.getMessage());
            return null;
        }
    }
}

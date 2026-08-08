package com.roomly.notification.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.common.messaging.EventType;
import com.roomly.notification.dto.request.UpdateNotificationPreferenceRequest;
import com.roomly.notification.dto.response.NotificationPreferenceResponse;
import com.roomly.notification.mapper.NotificationMapper;
import com.roomly.notification.model.NotificationChannel;
import com.roomly.notification.model.NotificationPreference;
import com.roomly.notification.repository.NotificationPreferenceRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * A user without a stored row is opted in to both channels, so preferences only
 * need to be persisted once the user actually changes something.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PreferenceService {

    private final NotificationPreferenceRepository preferenceRepository;
    private final NotificationMapper notificationMapper;

    @Transactional(readOnly = true)
    public List<NotificationPreferenceResponse> getPreferences(Long userId) {
        return preferenceRepository.findByUserId(userId).stream()
                .map(notificationMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public boolean isChannelEnabled(Long userId, EventType eventType, NotificationChannel channel) {
        return preferenceRepository.findByUserIdAndEventType(userId, eventType)
                .map(preference -> channel == NotificationChannel.EMAIL
                        ? Boolean.TRUE.equals(preference.getEmailEnabled())
                        : Boolean.TRUE.equals(preference.getInAppEnabled()))
                .orElse(true);
    }

    @Transactional
    public NotificationPreferenceResponse update(Long userId, UpdateNotificationPreferenceRequest request) {
        NotificationPreference preference = preferenceRepository
                .findByUserIdAndEventType(userId, request.getEventType())
                .orElseGet(() -> NotificationPreference.builder()
                        .userId(userId)
                        .eventType(request.getEventType())
                        .build());

        preference.setInAppEnabled(request.getInAppEnabled());
        preference.setEmailEnabled(request.getEmailEnabled());

        NotificationPreference saved = preferenceRepository.save(preference);
        log.info("[PreferenceService] Updated preference for user {} on {}", userId, request.getEventType());
        return notificationMapper.toResponse(saved);
    }
}

package com.roomly.notification.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.common.messaging.DomainEvent;
import com.roomly.notification.client.AuthInternalClient;
import com.roomly.notification.client.dto.InternalUserResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Decides who should be notified for an event. Customer events carry an
 * explicit recipient user id; staff events instead carry a hotel id plus one or
 * more roles, which are expanded through auth-service.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecipientResolver {

    private static final String GUEST_EMAIL_KEY = "guestEmail";
    private static final String GUEST_NAME_KEY = "guestName";

    private final AuthInternalClient authInternalClient;

    public List<Recipient> resolve(DomainEvent event) {
        Map<Long, Recipient> recipients = new LinkedHashMap<>();

        if (event.getRecipientUserId() != null) {
            Recipient recipient = resolveSingleUser(event);
            if (recipient != null) {
                recipients.put(recipient.getUserId(), recipient);
            }
        }

        if (event.getRecipientRole() != null && !event.getRecipientRole().isBlank()) {
            for (String role : event.getRecipientRole().split(",")) {
                resolveByRole(event.getRecipientHotelId(), role.trim())
                        .forEach(recipient -> recipients.putIfAbsent(recipient.getUserId(), recipient));
            }
        }

        if (recipients.isEmpty()) {
            log.warn("[RecipientResolver] No recipient resolved for {} ({})",
                    event.getEventType(), event.getEventId());
        }
        return new ArrayList<>(recipients.values());
    }

    private Recipient resolveSingleUser(DomainEvent event) {
        Long userId = event.getRecipientUserId();
        String fallbackEmail = event.getString(GUEST_EMAIL_KEY);
        String fallbackName = event.getString(GUEST_NAME_KEY);

        try {
            InternalUserResponse user = authInternalClient.getById(userId);
            if (user != null && user.getEmail() != null) {
                return new Recipient(user.getId(), user.getEmail(), user.getFullName());
            }
        } catch (Exception ex) {
            log.warn("[RecipientResolver] Lookup of user {} failed ({}), falling back to event payload",
                    userId, ex.getMessage());
        }
        return new Recipient(userId, fallbackEmail, fallbackName);
    }

    private List<Recipient> resolveByRole(Long hotelId, String role) {
        if (role.isEmpty()) {
            return List.of();
        }
        try {
            List<InternalUserResponse> users = authInternalClient.findByHotelAndRole(hotelId, role);
            return users.stream()
                    .map(user -> new Recipient(user.getId(), user.getEmail(), user.getFullName()))
                    .toList();
        } catch (Exception ex) {
            log.error("[RecipientResolver] Failed to resolve role {} for hotel {}: {}", role, hotelId,
                    ex.getMessage());
            return List.of();
        }
    }
}

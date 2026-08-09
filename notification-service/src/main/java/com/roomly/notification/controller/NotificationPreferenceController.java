package com.roomly.notification.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.common.security.jwt.UserPrincipal;
import com.roomly.notification.dto.request.UpdateNotificationPreferenceRequest;
import com.roomly.notification.dto.response.NotificationPreferenceResponse;
import com.roomly.notification.service.PreferenceService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/notifications/preferences")
@RequiredArgsConstructor
public class NotificationPreferenceController {

        private final PreferenceService preferenceService;

        @GetMapping
        public ResponseEntity<List<NotificationPreferenceResponse>> getPreferences(
                        @AuthenticationPrincipal UserPrincipal principal) {
                log.info("[NotificationPreferenceController] REST request to fetch preferences for user: {}",
                                principal.getUserId());
                List<NotificationPreferenceResponse> response = preferenceService.getPreferences(principal.getUserId());
                log.info("[NotificationPreferenceController] Successfully retrieved {} preferences for user: {}",
                                response.size(), principal.getUserId());
                return ResponseEntity.ok(response);
        }

        @PatchMapping
        public ResponseEntity<NotificationPreferenceResponse> update(
                        @AuthenticationPrincipal UserPrincipal principal,
                        @Valid @RequestBody UpdateNotificationPreferenceRequest request) {
                log.info(
                                "[NotificationPreferenceController] REST request to update preference for user: {}, eventType: {}, inApp={}, email={}",
                                principal.getUserId(), request.getEventType(), request.getInAppEnabled(),
                                request.getEmailEnabled());
                NotificationPreferenceResponse response = preferenceService.update(principal.getUserId(), request);
                log.info("[NotificationPreferenceController] Successfully updated preference for user: {}",
                                principal.getUserId());
                return ResponseEntity.ok(response);
        }
}

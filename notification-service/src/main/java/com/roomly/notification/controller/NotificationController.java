package com.roomly.notification.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.common.messaging.EventType;
import com.common.security.jwt.UserPrincipal;
import com.roomly.notification.dto.response.NotificationResponse;
import com.roomly.notification.dto.response.UnreadCountResponse;
import com.roomly.notification.service.NotificationService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * The recipient is always taken from the JWT, never from the request, so one
 * user can never read another user's notifications.
 */
@Slf4j
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public ResponseEntity<Page<NotificationResponse>> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) EventType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        log.info("[NotificationController] REST request to fetch notifications for user: {}, type: {}", principal.getUserId(), type);
        Pageable pageable = PageRequest.of(page, size);
        Page<NotificationResponse> response = notificationService.list(principal.getUserId(), type, pageable);
        log.info("[NotificationController] Successfully retrieved {} notifications for user: {}", response.getNumberOfElements(), principal.getUserId());
        return ResponseEntity.ok(response);
    }

    /** Alias matching the product API plan ({@code GET /my}). */
    @GetMapping("/my")
    public ResponseEntity<Page<NotificationResponse>> listMine(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) EventType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        log.info("[NotificationController] REST request to fetch 'my' notifications for user: {}", principal.getUserId());
        return list(principal, type, page, size);
    }

    @GetMapping("/unread")
    public ResponseEntity<Page<NotificationResponse>> listUnread(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        log.info("[NotificationController] REST request to fetch unread notifications for user: {}", principal.getUserId());
        Pageable pageable = PageRequest.of(page, size);
        Page<NotificationResponse> response = notificationService.listUnread(principal.getUserId(), pageable);
        log.info("[NotificationController] Successfully retrieved {} unread notifications", response.getNumberOfElements());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/unread-count")
    public ResponseEntity<UnreadCountResponse> unreadCount(@AuthenticationPrincipal UserPrincipal principal) {
        log.info("[NotificationController] REST request to fetch unread notification count for user: {}", principal.getUserId());
        long count = notificationService.countUnread(principal.getUserId());
        log.info("[NotificationController] Unread count for user {}: {}", principal.getUserId(), count);
        return ResponseEntity.ok(UnreadCountResponse.builder().unreadCount(count).build());
    }

    @GetMapping("/{id}")
    public ResponseEntity<NotificationResponse> getById(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        log.info("[NotificationController] REST request to fetch notification ID: {} for user: {}", id, principal.getUserId());
        NotificationResponse response = notificationService.getById(principal.getUserId(), id);
        log.info("[NotificationController] Successfully retrieved notification ID: {}", id);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<NotificationResponse> markAsRead(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        log.info("[NotificationController] REST request to mark notification ID: {} as read for user: {}", id, principal.getUserId());
        NotificationResponse response = notificationService.markAsRead(principal.getUserId(), id);
        log.info("[NotificationController] Successfully marked notification ID: {} as read", id);
        return ResponseEntity.ok(response);
    }

    /** Alias for clients that prefer POST over PATCH. */
    @PostMapping("/{id}/read")
    public ResponseEntity<NotificationResponse> markAsReadPost(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return markAsRead(principal, id);
    }

    @PatchMapping("/read-all")
    public ResponseEntity<UnreadCountResponse> markAllAsRead(@AuthenticationPrincipal UserPrincipal principal) {
        log.info("[NotificationController] REST request to mark all notifications as read for user: {}", principal.getUserId());
        notificationService.markAllAsRead(principal.getUserId());
        long unreadCount = notificationService.countUnread(principal.getUserId());
        log.info("[NotificationController] All notifications marked as read for user: {}. Unread count remaining: {}", principal.getUserId(), unreadCount);
        return ResponseEntity.ok(UnreadCountResponse.builder()
                .unreadCount(unreadCount)
                .build());
    }
}

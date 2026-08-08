package com.roomly.notification.controller.admin;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.common.messaging.EventType;
import com.roomly.notification.dto.request.SendNotificationRequest;
import com.roomly.notification.dto.response.NotificationResponse;
import com.roomly.notification.model.NotificationChannel;
import com.roomly.notification.service.NotificationService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/admin/notifications")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminNotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public ResponseEntity<Page<NotificationResponse>> search(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) EventType type,
            @RequestParam(required = false) NotificationChannel channel,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        log.info("[AdminNotificationController] REST request to search notifications. userId: {}, type: {}, channel: {}", userId, type, channel);
        Pageable pageable = PageRequest.of(page, size);
        Page<NotificationResponse> response = notificationService.search(userId, type, channel, pageable);
        log.info("[AdminNotificationController] Successfully retrieved {} notifications", response.getNumberOfElements());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/send")
    public ResponseEntity<Void> send(@Valid @RequestBody SendNotificationRequest request) {
        log.info("[AdminNotificationController] REST request for manual dispatch of {} to {} recipient(s)",
                request.getEventType(), request.getUserIds().size());
        int dispatched = notificationService.sendManual(request);
        log.info("[AdminNotificationController] Successfully dispatched {} notifications", dispatched);
        return ResponseEntity.status(HttpStatus.ACCEPTED).build();
    }
}

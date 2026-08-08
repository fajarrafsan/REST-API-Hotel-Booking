package com.roomly.notification.controller.internal;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.common.messaging.DomainEvent;
import com.common.messaging.EventType;
import com.common.messaging.ReferenceType;
import com.roomly.notification.dto.request.SendNotificationRequest;
import com.roomly.notification.service.NotificationDispatcher;
import com.roomly.notification.service.NotificationService;
import com.roomly.notification.service.TemplateRenderer.RenderedMessage;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

/**
 * Service-to-service entry points protected by {@code X-Internal-Token}.
 * Prefer RabbitMQ domain events for normal flows; these endpoints exist for
 * operational / sync fallbacks.
 */
@Slf4j
@RestController
@RequestMapping("/api/internal/notifications")
@RequiredArgsConstructor
public class InternalNotificationController {

    private final NotificationService notificationService;
    private final NotificationDispatcher notificationDispatcher;

    @PostMapping
    public ResponseEntity<Void> create(@Valid @RequestBody InternalSendRequest request) {
        dispatchSingle(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).build();
    }

    @PostMapping("/send")
    public ResponseEntity<Void> send(@Valid @RequestBody SendNotificationRequest request) {
        log.info("[InternalNotification] send {} to {} user(s)",
                request.getEventType(), request.getUserIds().size());
        notificationService.sendManual(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).build();
    }

    @PostMapping("/bulk")
    public ResponseEntity<Map<String, Object>> bulk(@Valid @RequestBody List<InternalSendRequest> requests) {
        int accepted = 0;
        for (InternalSendRequest request : requests) {
            dispatchSingle(request);
            accepted++;
        }
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(Map.of("accepted", accepted));
    }

    private void dispatchSingle(InternalSendRequest request) {
        DomainEvent event = DomainEvent.of(
                request.getEventType(),
                request.getReferenceType() != null ? request.getReferenceType() : ReferenceType.BOOKING,
                request.getReferenceId())
                .recipientUserId(request.getUserId())
                .data(request.getVariables() != null ? request.getVariables() : new HashMap<>())
                .source("internal")
                .build();

        RenderedMessage override = request.getTitle() == null || request.getMessage() == null
                ? null
                : new RenderedMessage(request.getTitle(), request.getMessage());

        notificationDispatcher.dispatch(event, override);
        log.info("[InternalNotification] Dispatched {} for user {}", request.getEventType(), request.getUserId());
    }

    @Getter
    @Setter
    public static class InternalSendRequest {

        @NotNull
        private Long userId;

        @NotNull
        private EventType eventType;

        private ReferenceType referenceType;
        private Long referenceId;
        private String title;
        private String message;
        private Map<String, Object> variables = new HashMap<>();
    }
}

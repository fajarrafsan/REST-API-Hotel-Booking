package com.roomly.notification.controller.admin;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.roomly.notification.dto.request.CreateNotificationTemplateRequest;
import com.roomly.notification.dto.request.UpdateNotificationTemplateRequest;
import com.roomly.notification.dto.response.NotificationTemplateResponse;
import com.roomly.notification.service.TemplateService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/admin/notification-templates")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminNotificationTemplateController {

    private final TemplateService templateService;

    @GetMapping
    public ResponseEntity<List<NotificationTemplateResponse>> list() {
        log.info("[AdminNotificationTemplateController] REST request to fetch all notification templates");
        List<NotificationTemplateResponse> response = templateService.list();
        log.info("[AdminNotificationTemplateController] Successfully retrieved {} templates", response.size());
        return ResponseEntity.ok(response);
    }

    @PostMapping
    public ResponseEntity<NotificationTemplateResponse> create(
            @Valid @RequestBody CreateNotificationTemplateRequest request) {
        log.info("[AdminNotificationTemplateController] REST request to create template for event: {}, channel: {}", request.getEventType(), request.getChannel());
        NotificationTemplateResponse response = templateService.create(request);
        log.info("[AdminNotificationTemplateController] Successfully created template ID: {}", response.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<NotificationTemplateResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateNotificationTemplateRequest request) {
        log.info("[AdminNotificationTemplateController] REST request to update template ID: {}", id);
        NotificationTemplateResponse response = templateService.update(id, request);
        log.info("[AdminNotificationTemplateController] Successfully updated template ID: {}", response.getId());
        return ResponseEntity.ok(response);
    }
}

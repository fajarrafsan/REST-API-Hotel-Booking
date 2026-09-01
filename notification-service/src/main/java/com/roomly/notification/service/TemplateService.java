package com.roomly.notification.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.roomly.notification.dto.request.CreateNotificationTemplateRequest;
import com.roomly.notification.dto.request.UpdateNotificationTemplateRequest;
import com.roomly.notification.dto.response.NotificationTemplateResponse;
import com.roomly.notification.exception.BadRequestException;
import com.roomly.notification.exception.ResourceNotFoundException;
import com.roomly.notification.mapper.NotificationMapper;
import com.roomly.notification.model.NotificationTemplate;
import com.roomly.notification.repository.NotificationTemplateRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class TemplateService {

    private final NotificationTemplateRepository templateRepository;
    private final NotificationMapper notificationMapper;

    @Transactional(readOnly = true)
    public List<NotificationTemplateResponse> list() {
        return templateRepository.findAllByOrderByEventTypeAscChannelAsc().stream()
                .map(notificationMapper::toResponse)
                .toList();
    }

    @Transactional
    public NotificationTemplateResponse create(CreateNotificationTemplateRequest request) {
        templateRepository.findByEventTypeAndChannel(request.getEventType(), request.getChannel())
                .ifPresent(existing -> {
                    throw new BadRequestException("A template already exists for %s on channel %s"
                            .formatted(request.getEventType(), request.getChannel()));
                });

        NotificationTemplate template = NotificationTemplate.builder()
                .eventType(request.getEventType())
                .channel(request.getChannel())
                .titleTemplate(request.getTitleTemplate())
                .messageTemplate(request.getMessageTemplate())
                .isActive(request.getIsActive() == null || request.getIsActive())
                .build();

        NotificationTemplate saved = templateRepository.save(template);
        log.info("[TemplateService] Created template {} for {}/{}", saved.getId(), saved.getEventType(),
                saved.getChannel());
        return notificationMapper.toResponse(saved);
    }

    @Transactional
    public NotificationTemplateResponse update(Long id, UpdateNotificationTemplateRequest request) {
        validateNonBlankPatch("titleTemplate", request.getTitleTemplate());
        validateNonBlankPatch("messageTemplate", request.getMessageTemplate());

        NotificationTemplate template = templateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Template not found with id: " + id));

        if (request.getTitleTemplate() != null) {
            template.setTitleTemplate(request.getTitleTemplate());
        }
        if (request.getMessageTemplate() != null) {
            template.setMessageTemplate(request.getMessageTemplate());
        }
        if (request.getIsActive() != null) {
            template.setIsActive(request.getIsActive());
        }

        NotificationTemplate saved = templateRepository.save(template);
        log.info("[TemplateService] Updated template {}", saved.getId());
        return notificationMapper.toResponse(saved);
    }

    private void validateNonBlankPatch(String fieldName, String value) {
        if (value != null && value.isBlank()) {
            throw new BadRequestException(fieldName + " must not be blank when provided");
        }
    }
}

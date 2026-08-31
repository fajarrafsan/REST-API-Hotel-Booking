package com.roomly.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.common.messaging.DomainEvent;
import com.common.messaging.EventType;
import com.roomly.notification.dto.request.SendNotificationRequest;
import com.roomly.notification.dto.request.UpdateNotificationTemplateRequest;
import com.roomly.notification.exception.BadRequestException;
import com.roomly.notification.mapper.NotificationMapper;
import com.roomly.notification.model.NotificationTemplate;
import com.roomly.notification.repository.NotificationRepository;
import com.roomly.notification.repository.NotificationTemplateRepository;
import com.roomly.notification.service.TemplateRenderer.RenderedMessage;

class NotificationManualOverrideServiceTest {

    @Test
    void sendManualRejectsPartialOverrideWithoutDispatching() {
        NotificationDispatcher dispatcher = mock(NotificationDispatcher.class);
        NotificationService service = new NotificationService(
                mock(NotificationRepository.class), mock(NotificationMapper.class), dispatcher);
        SendNotificationRequest request = request("Custom title", null);

        assertThatThrownBy(() -> service.sendManual(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("both be provided");

        verify(dispatcher, never()).dispatch(any(), any());
    }

    @Test
    void sendManualUsesTemplateWhenBothOverrideFieldsAreOmitted() {
        NotificationDispatcher dispatcher = mock(NotificationDispatcher.class);
        NotificationService service = new NotificationService(
                mock(NotificationRepository.class), mock(NotificationMapper.class), dispatcher);

        service.sendManual(request(null, null));

        verify(dispatcher).dispatch(any(DomainEvent.class), isNull());
    }

    @Test
    void sendManualDispatchesCompleteOverride() {
        NotificationDispatcher dispatcher = mock(NotificationDispatcher.class);
        NotificationService service = new NotificationService(
                mock(NotificationRepository.class), mock(NotificationMapper.class), dispatcher);

        service.sendManual(request("Custom title", "Custom message"));

        ArgumentCaptor<RenderedMessage> override = ArgumentCaptor.forClass(RenderedMessage.class);
        verify(dispatcher).dispatch(any(DomainEvent.class), override.capture());
        assertThat(override.getValue().title()).isEqualTo("Custom title");
        assertThat(override.getValue().message()).isEqualTo("Custom message");
    }

    @Test
    void templateServiceRejectsBlankPatchWhenControllerValidationIsBypassed() {
        NotificationTemplateRepository repository = mock(NotificationTemplateRepository.class);
        TemplateService service = new TemplateService(repository, mock(NotificationMapper.class));
        UpdateNotificationTemplateRequest request = new UpdateNotificationTemplateRequest();
        request.setTitleTemplate("   ");

        assertThatThrownBy(() -> service.update(1L, request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("titleTemplate must not be blank");

        verify(repository, never()).findById(any());
        verify(repository, never()).save(any());
    }

    @Test
    void templateServiceAcceptsNonBlankPartialPatch() {
        NotificationTemplateRepository repository = mock(NotificationTemplateRepository.class);
        NotificationMapper mapper = mock(NotificationMapper.class);
        TemplateService service = new TemplateService(repository, mapper);
        NotificationTemplate template = NotificationTemplate.builder()
                .id(1L)
                .titleTemplate("Old title")
                .messageTemplate("Old message")
                .isActive(true)
                .build();
        when(repository.findById(1L)).thenReturn(Optional.of(template));
        when(repository.save(template)).thenReturn(template);
        UpdateNotificationTemplateRequest request = new UpdateNotificationTemplateRequest();
        request.setMessageTemplate("Updated message");

        service.update(1L, request);

        assertThat(template.getTitleTemplate()).isEqualTo("Old title");
        assertThat(template.getMessageTemplate()).isEqualTo("Updated message");
    }

    private SendNotificationRequest request(String title, String message) {
        SendNotificationRequest request = new SendNotificationRequest();
        request.setUserIds(List.of(1L));
        request.setEventType(EventType.BOOKING_CONFIRMED);
        request.setTitle(title);
        request.setMessage(message);
        return request;
    }
}

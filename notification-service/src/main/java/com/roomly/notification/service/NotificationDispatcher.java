package com.roomly.notification.service;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.common.messaging.DomainEvent;
import com.common.messaging.EventType;
import com.roomly.notification.config.NotificationProperties;
import com.roomly.notification.model.DeliveryStatus;
import com.roomly.notification.model.Notification;
import com.roomly.notification.model.NotificationChannel;
import com.roomly.notification.service.TemplateRenderer.RenderedMessage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Turns one incoming event into the concrete notification rows and outbound
 * emails it implies.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationDispatcher {

    /**
     * Payment cancel is a side-effect of booking cancel (or precedes it via
     * payment-sync). Customers should receive a single BOOKING_CANCELLED notice.
     */
    private static final Set<EventType> SILENT_EVENTS = EnumSet.of(EventType.PAYMENT_CANCELLED);

    /**
     * Customer emails only for high-signal moments: paid confirmation, invoice,
     * cancel, and refund outcomes. Everything else stays IN_APP for the frontend.
     */
    private static final Set<EventType> EMAIL_EVENTS = EnumSet.of(
            EventType.BOOKING_CONFIRMED,
            EventType.INVOICE_ISSUED,
            EventType.BOOKING_CANCELLED,
            EventType.BOOKING_NO_SHOW,
            EventType.REFUND_SUCCESS,
            EventType.REFUND_FAILED);

    private final RecipientResolver recipientResolver;
    private final TemplateRenderer templateRenderer;
    private final PreferenceService preferenceService;
    private final EmailService emailService;
    private final NotificationWriter notificationWriter;
    private final NotificationProperties notificationProperties;

    public void dispatch(DomainEvent event) {
        dispatch(event, null);
    }

    /**
     * @param override wording supplied by an admin, bypassing the stored
     *                 template when present
     */
    public void dispatch(DomainEvent event, RenderedMessage override) {
        if (event.getEventType() != null && SILENT_EVENTS.contains(event.getEventType())) {
            log.info("[NotificationDispatcher] Skipping silent event {}", event.getEventType());
            return;
        }
        List<Recipient> recipients = recipientResolver.resolve(event);
        for (Recipient recipient : recipients) {
            dispatchTo(event, recipient, override);
        }
    }

    private void dispatchTo(DomainEvent event, Recipient recipient, RenderedMessage override) {
        Map<String, Object> data = enrich(event, recipient);

        if (preferenceService.isChannelEnabled(recipient.getUserId(), event.getEventType(),
                NotificationChannel.IN_APP)) {
            createInApp(event, recipient, data, override);
        }

        boolean emailAllowed = event.getEventType() != null && EMAIL_EVENTS.contains(event.getEventType());
        if (emailAllowed
                && recipient.hasEmail()
                && preferenceService.isChannelEnabled(recipient.getUserId(), event.getEventType(),
                        NotificationChannel.EMAIL)) {
            createEmail(event, recipient, data, override);
        }
    }

    private void createInApp(DomainEvent event, Recipient recipient, Map<String, Object> data,
            RenderedMessage override) {
        RenderedMessage rendered = resolveMessage(event, NotificationChannel.IN_APP, data, override);
        if (rendered == null) {
            return;
        }
        Notification saved = notificationWriter.persist(
                event, recipient, NotificationChannel.IN_APP, rendered, DeliveryStatus.SENT);
        if (saved != null) {
            emailService.logInAppDelivery(saved);
        }
    }

    private void createEmail(DomainEvent event, Recipient recipient, Map<String, Object> data,
            RenderedMessage override) {
        RenderedMessage rendered = resolveMessage(event, NotificationChannel.EMAIL, data, override);
        if (rendered == null) {
            return;
        }
        Notification saved = notificationWriter.persist(
                event, recipient, NotificationChannel.EMAIL, rendered, DeliveryStatus.PENDING);
        if (saved != null) {
            emailService.sendAsync(saved.getId(), recipient.getEmail(), rendered.title(), rendered.message());
        }
    }

    private RenderedMessage resolveMessage(DomainEvent event, NotificationChannel channel, Map<String, Object> data,
            RenderedMessage override) {
        if (override == null) {
            return templateRenderer.render(event.getEventType(), channel, data);
        }
        return new RenderedMessage(
                templateRenderer.substitute(override.title(), data),
                templateRenderer.substitute(override.message(), data));
    }

    private Map<String, Object> enrich(DomainEvent event, Recipient recipient) {
        Map<String, Object> data = new HashMap<>();
        if (event.getData() != null) {
            data.putAll(event.getData());
        }
        if (recipient.getName() != null) {
            data.putIfAbsent("guestName", recipient.getName());
            data.putIfAbsent("recipientName", recipient.getName());
        }
        String baseUrl = notificationProperties.getFrontend() != null
                ? notificationProperties.getFrontend().getBaseUrl()
                : null;
        if (baseUrl != null && !baseUrl.isBlank()) {
            data.putIfAbsent("frontendBaseUrl", baseUrl);
        } else {
            data.putIfAbsent("frontendBaseUrl", "http://localhost:5173");
        }
        return data;
    }
}

package com.roomly.notification.listener;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.support.ListenerExecutionFailedException;
import org.springframework.stereotype.Component;

import com.common.messaging.DomainEvent;
import com.roomly.notification.config.RabbitMQConfig;
import com.roomly.notification.service.NotificationDispatcher;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Single entry point for every event on {@code notification.queue}. Messages
 * that cannot be interpreted are acknowledged rather than requeued, because an
 * endlessly redelivered bad message would block the whole queue; retryable
 * failures are rethrown so the container's retry policy and DLQ take over.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DomainEventListener {

    private final NotificationDispatcher notificationDispatcher;

    @RabbitListener(queues = RabbitMQConfig.NOTIFICATION_QUEUE)
    public void onEvent(DomainEvent event) {
        if (event == null || event.getEventType() == null) {
            log.warn("[DomainEventListener] Discarding message without an event type");
            return;
        }

        log.info("[DomainEventListener] Received {} ({}) from {}",
                event.getEventType(), event.getEventId(), event.getSource());
        try {
            notificationDispatcher.dispatch(event);
        } catch (Exception ex) {
            log.error("[DomainEventListener] Failed to process {} ({}): {}",
                    event.getEventType(), event.getEventId(), ex.getMessage(), ex);
            throw new ListenerExecutionFailedException("Failed to process " + event.getEventType(), ex);
        }
    }
}

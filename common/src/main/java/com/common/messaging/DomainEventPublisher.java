package com.common.messaging;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Bridges Spring application events to RabbitMQ. Services publish a
 * {@link DomainEvent} through {@code ApplicationEventPublisher} while still
 * inside their transaction; the message only reaches the broker once that
 * transaction commits, so a rollback never produces a notification.
 */
@Slf4j
@RequiredArgsConstructor
public class DomainEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handle(DomainEvent event) {
        publish(event);
    }

    public void publish(DomainEvent event) {
        if (event == null || event.getEventType() == null) {
            log.warn("[DomainEventPublisher] Skipping event with no type");
            return;
        }
        String routingKey = event.getEventType().getRoutingKey();
        try {
            rabbitTemplate.convertAndSend(RoutingKeys.EXCHANGE, routingKey, event);
            log.info("[DomainEventPublisher] Published {} ({}) for {} #{}",
                    event.getEventType(), event.getEventId(), event.getReferenceType(), event.getReferenceId());
        } catch (Exception ex) {
            log.error("[DomainEventPublisher] Failed to publish {} with routing key {}: {}",
                    event.getEventType(), routingKey, ex.getMessage(), ex);
        }
    }
}

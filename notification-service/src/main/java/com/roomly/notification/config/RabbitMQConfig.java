package com.roomly.notification.config;

import java.util.List;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarable;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The queue subscribes with wildcards rather than one binding per event, so a
 * newly published event type is picked up without a broker change.
 */
@Configuration
public class RabbitMQConfig {

    public static final String NOTIFICATION_QUEUE = "notification.queue";
    public static final String NOTIFICATION_DLQ = "notification.dlq";
    public static final String DEAD_LETTER_EXCHANGE = "roomly.events.dlx";
    public static final String DEAD_LETTER_ROUTING_KEY = "notification.dead";

    private static final List<String> SUBSCRIBED_PATTERNS = List.of(
            "booking.#",
            "payment.#",
            "refund.#",
            "invoice.#",
            "stay.#",
            "housekeeping.#");

    @Bean
    public TopicExchange deadLetterExchange() {
        return new TopicExchange(DEAD_LETTER_EXCHANGE, true, false);
    }

    @Bean
    public Queue notificationQueue() {
        return QueueBuilder.durable(NOTIFICATION_QUEUE)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(DEAD_LETTER_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue notificationDeadLetterQueue() {
        return QueueBuilder.durable(NOTIFICATION_DLQ).build();
    }

    @Bean
    public Binding notificationDeadLetterBinding(Queue notificationDeadLetterQueue, TopicExchange deadLetterExchange) {
        return BindingBuilder.bind(notificationDeadLetterQueue)
                .to(deadLetterExchange)
                .with(DEAD_LETTER_ROUTING_KEY);
    }

    @Bean
    public Declarables notificationBindings(Queue notificationQueue, TopicExchange roomlyEventsExchange) {
        List<Declarable> bindings = SUBSCRIBED_PATTERNS.stream()
                .map(pattern -> (Declarable) BindingBuilder.bind(notificationQueue)
                        .to(roomlyEventsExchange)
                        .with(pattern))
                .toList();
        return new Declarables(bindings.toArray(new Declarable[0]));
    }
}

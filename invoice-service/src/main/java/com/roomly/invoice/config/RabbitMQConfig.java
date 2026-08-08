package com.roomly.invoice.config;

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

import com.common.messaging.RoutingKeys;

/**
 * Unlike notification-service this queue subscribes to two exact routing keys
 * rather than wildcards: an invoice is a financial document, so it must only be
 * driven by events that actually settle money. Note that {@code invoice.*}
 * events published by this service are deliberately not bound here.
 */
@Configuration
public class RabbitMQConfig {

    public static final String INVOICE_QUEUE = "invoice.queue";
    public static final String INVOICE_DLQ = "invoice.dlq";
    public static final String DEAD_LETTER_EXCHANGE = "roomly.events.dlx";
    public static final String DEAD_LETTER_ROUTING_KEY = "invoice.dead";

    private static final List<String> SUBSCRIBED_ROUTING_KEYS = List.of(
            RoutingKeys.PAYMENT_SUCCESS,
            RoutingKeys.REFUND_SUCCESS);

    @Bean
    public TopicExchange deadLetterExchange() {
        return new TopicExchange(DEAD_LETTER_EXCHANGE, true, false);
    }

    @Bean
    public Queue invoiceQueue() {
        return QueueBuilder.durable(INVOICE_QUEUE)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(DEAD_LETTER_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue invoiceDeadLetterQueue() {
        return QueueBuilder.durable(INVOICE_DLQ).build();
    }

    @Bean
    public Binding invoiceDeadLetterBinding(Queue invoiceDeadLetterQueue, TopicExchange deadLetterExchange) {
        return BindingBuilder.bind(invoiceDeadLetterQueue)
                .to(deadLetterExchange)
                .with(DEAD_LETTER_ROUTING_KEY);
    }

    @Bean
    public Declarables invoiceBindings(Queue invoiceQueue, TopicExchange roomlyEventsExchange) {
        List<Declarable> bindings = SUBSCRIBED_ROUTING_KEYS.stream()
                .map(routingKey -> (Declarable) BindingBuilder.bind(invoiceQueue)
                        .to(roomlyEventsExchange)
                        .with(routingKey))
                .toList();
        return new Declarables(bindings.toArray(new Declarable[0]));
    }
}

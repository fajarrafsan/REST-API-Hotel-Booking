package com.roomly.invoice.listener;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.support.ListenerExecutionFailedException;
import org.springframework.stereotype.Component;

import com.common.messaging.DomainEvent;
import com.roomly.invoice.config.RabbitMQConfig;
import com.roomly.invoice.exception.BadRequestException;
import com.roomly.invoice.exception.ResourceNotFoundException;
import com.roomly.invoice.service.InvoiceGenerationService;
import com.roomly.invoice.service.InvoiceService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Drives invoice creation off the money events instead of a direct call from
 * payment-service, so a slow or restarting invoice-service can never delay or
 * fail a customer's payment.
 *
 * <p>Messages that make no sense are acknowledged rather than requeued — an
 * endlessly redelivered bad message would stall the queue — while genuine
 * failures are rethrown so the container's retry policy and the DLQ take over.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventListener {

    private final InvoiceGenerationService invoiceGenerationService;
    private final InvoiceService invoiceService;

    @RabbitListener(queues = RabbitMQConfig.INVOICE_QUEUE)
    public void onEvent(DomainEvent event) {
        if (event == null || event.getEventType() == null) {
            log.warn("[PaymentEventListener] Discarding message without an event type");
            return;
        }

        log.info("[PaymentEventListener] Received {} ({}) from {}",
                event.getEventType(), event.getEventId(), event.getSource());

        try {
            switch (event.getEventType()) {
                case PAYMENT_SUCCESS -> handlePaymentSuccess(event);
                case REFUND_SUCCESS -> handleRefundSuccess(event);
                default -> log.debug("[PaymentEventListener] Ignoring {}", event.getEventType());
            }
        } catch (BadRequestException | ResourceNotFoundException ex) {
            // Permanent business miss — retrying would produce the same outcome.
            log.warn("[PaymentEventListener] Skipping {} ({}): {}",
                    event.getEventType(), event.getEventId(), ex.getMessage());
        } catch (Exception ex) {
            log.error("[PaymentEventListener] Failed to process {} ({}): {}",
                    event.getEventType(), event.getEventId(), ex.getMessage(), ex);
            throw new ListenerExecutionFailedException("Failed to process " + event.getEventType(), ex);
        }
    }

    private void handlePaymentSuccess(DomainEvent event) {
        Long paymentId = asLong(event.get("paymentId"));
        if (paymentId == null) {
            paymentId = event.getReferenceId();
        }
        if (paymentId == null) {
            log.warn("[PaymentEventListener] Discarding {} without a payment id", event.getEventId());
            return;
        }
        invoiceGenerationService.generateFromPayment(paymentId);
    }

    private void handleRefundSuccess(DomainEvent event) {
        Long bookingId = asLong(event.get("bookingId"));
        if (bookingId == null) {
            log.warn("[PaymentEventListener] Discarding {} without a booking id", event.getEventId());
            return;
        }
        invoiceService.markRefundedByBookingId(bookingId,
                "Refund settled for payment " + event.getString("paymentCode"));
    }

    /**
     * JSON numbers arrive as Integer or Long depending on magnitude.
     */
    private Long asLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}

package com.payment_service.event;

import java.util.HashMap;
import java.util.Map;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.common.messaging.DomainEvent;
import com.common.messaging.EventType;
import com.common.messaging.ReferenceType;
import com.payment_service.payment.models.Payment;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Events are handed to Spring rather than the broker directly, so the shared
 * {@code DomainEventPublisher} can hold them until the surrounding transaction
 * commits.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventPublisher {

    private static final String SOURCE = "payment-service";

    private final ApplicationEventPublisher applicationEventPublisher;

    public void publish(EventType eventType, Payment payment) {
        ReferenceType referenceType = eventType.name().startsWith("REFUND")
                ? ReferenceType.REFUND
                : ReferenceType.PAYMENT;

        DomainEvent event = DomainEvent.of(eventType, referenceType, payment.getId())
                .source(SOURCE)
                .recipientUserId(payment.getUserId())
                .recipientHotelId(payment.getHotelId())
                .data(toData(payment))
                .build();

        log.debug("[PaymentEventPublisher] Queued {} for payment {}", eventType, payment.getPaymentCode());
        applicationEventPublisher.publishEvent(event);
    }

    private Map<String, Object> toData(Payment payment) {
        Map<String, Object> data = new HashMap<>();
        data.put("paymentId", payment.getId());
        data.put("paymentCode", payment.getPaymentCode());
        data.put("orderId", payment.getOrderId());
        data.put("bookingId", payment.getBookingId());
        data.put("bookingCode", payment.getBookingCode());
        data.put("hotelId", payment.getHotelId());
        data.put("roomId", payment.getRoomId());
        data.put("amount", payment.getAmount());
        data.put("currency", payment.getCurrency());
        data.put("paymentMethod", payment.getPaymentMethod());
        data.put("failureReason", payment.getFailureReason());
        data.put("status", payment.getStatus());
        return data;
    }
}

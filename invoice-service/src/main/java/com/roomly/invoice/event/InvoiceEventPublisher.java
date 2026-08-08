package com.roomly.invoice.event;

import java.util.HashMap;
import java.util.Map;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.common.messaging.DomainEvent;
import com.common.messaging.EventType;
import com.common.messaging.ReferenceType;
import com.roomly.invoice.model.Invoice;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Events go through Spring first so the shared {@code DomainEventPublisher}
 * only hands them to the broker once the invoice transaction has committed.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InvoiceEventPublisher {

    private static final String SOURCE = "invoice-service";

    private final ApplicationEventPublisher applicationEventPublisher;

    public void publish(EventType eventType, Invoice invoice) {
        DomainEvent event = DomainEvent.of(eventType, ReferenceType.INVOICE, invoice.getId())
                .source(SOURCE)
                .recipientUserId(invoice.getUserId())
                .recipientHotelId(invoice.getHotelId())
                .data(toData(invoice))
                .build();

        log.debug("[InvoiceEventPublisher] Queued {} for invoice {}", eventType, invoice.getInvoiceNumber());
        applicationEventPublisher.publishEvent(event);
    }

    private Map<String, Object> toData(Invoice invoice) {
        Map<String, Object> data = new HashMap<>();
        data.put("invoiceId", invoice.getId());
        data.put("invoiceNumber", invoice.getInvoiceNumber());
        data.put("bookingId", invoice.getBookingId());
        data.put("bookingCode", invoice.getBookingCode());
        data.put("paymentCode", invoice.getPaymentCode());
        data.put("hotelId", invoice.getHotelId());
        data.put("hotelName", invoice.getHotelName());
        data.put("roomName", invoice.getRoomName());
        data.put("guestName", invoice.getCustomerName());
        data.put("checkInDate", invoice.getCheckInDate());
        data.put("checkOutDate", invoice.getCheckOutDate());
        data.put("nightsCount", invoice.getNightsCount());
        data.put("totalAmount", invoice.getTotalAmount());
        data.put("currency", invoice.getCurrency());
        data.put("invoiceDate", invoice.getInvoiceDate());
        data.put("status", invoice.getStatus());
        data.put("voidReason", invoice.getVoidReason());
        return data;
    }
}

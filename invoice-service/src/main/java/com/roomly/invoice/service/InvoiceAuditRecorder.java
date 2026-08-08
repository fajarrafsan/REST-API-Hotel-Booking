package com.roomly.invoice.service;

import org.springframework.stereotype.Component;

import com.roomly.invoice.model.Invoice;
import com.roomly.invoice.model.InvoiceEvent;
import com.roomly.invoice.model.InvoiceStatus;
import com.roomly.invoice.repository.InvoiceEventRepository;

import lombok.RequiredArgsConstructor;

/**
 * The invoice itself is immutable, so every state change is explained here
 * instead of being inferred from the row's current values.
 */
@Component
@RequiredArgsConstructor
public class InvoiceAuditRecorder {

    private final InvoiceEventRepository invoiceEventRepository;

    public void record(Invoice invoice, InvoiceStatus fromStatus, String eventType, String message) {
        invoiceEventRepository.save(InvoiceEvent.builder()
                .invoiceId(invoice.getId())
                .fromStatus(fromStatus)
                .toStatus(invoice.getStatus())
                .eventType(eventType)
                .message(message)
                .build());
    }
}

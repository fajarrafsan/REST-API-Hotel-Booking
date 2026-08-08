package com.roomly.invoice.service;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.roomly.invoice.model.Invoice;
import com.roomly.invoice.repository.InvoiceRepository;

import lombok.RequiredArgsConstructor;

/**
 * Isolates the insert in its own transaction so a unique-constraint collision
 * from a concurrent delivery only rolls back this short unit of work — not the
 * caller's transaction — and the caller can safely re-read the winner.
 */
@Component
@RequiredArgsConstructor
public class InvoiceWriter {

    private final InvoiceRepository invoiceRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Invoice saveNew(Invoice invoice) {
        return invoiceRepository.saveAndFlush(invoice);
    }
}

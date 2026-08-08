package com.roomly.invoice.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.common.messaging.EventType;
import com.common.security.jwt.UserPrincipal;
import com.roomly.invoice.dto.response.InvoiceEventResponse;
import com.roomly.invoice.dto.response.InvoiceResponse;
import com.roomly.invoice.dto.response.InvoiceSummaryResponse;
import com.roomly.invoice.event.InvoiceEventPublisher;
import com.roomly.invoice.exception.BadRequestException;
import com.roomly.invoice.exception.ResourceNotFoundException;
import com.roomly.invoice.mapper.InvoiceMapper;
import com.roomly.invoice.model.Invoice;
import com.roomly.invoice.model.InvoiceStatus;
import com.roomly.invoice.repository.InvoiceEventRepository;
import com.roomly.invoice.repository.InvoiceRepository;
import com.roomly.invoice.service.InvoiceAuditRecorder;
import com.roomly.invoice.service.InvoicePdfFile;
import com.roomly.invoice.service.InvoicePdfGenerator;
import com.roomly.invoice.service.InvoiceService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Reads and status transitions. Nothing here ever rewrites the figures on an
 * invoice: the only permitted changes are ISSUED to VOID and ISSUED to
 * REFUNDED, both of which are recorded in the audit trail.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InvoiceServiceImpl implements InvoiceService {

    private static final String ROLE_ADMIN = "ADMIN";

    private final InvoiceRepository invoiceRepository;
    private final InvoiceEventRepository invoiceEventRepository;
    private final InvoiceAuditRecorder invoiceAuditRecorder;
    private final InvoiceEventPublisher invoiceEventPublisher;
    private final InvoicePdfGenerator invoicePdfGenerator;
    private final InvoiceMapper invoiceMapper;

    @Override
    @Transactional(readOnly = true)
    public InvoiceResponse getById(Long invoiceId, UserPrincipal principal) {
        Invoice invoice = requireInvoice(invoiceId);
        assertReadable(invoice, principal);
        return invoiceMapper.toResponse(invoice);
    }

    @Override
    @Transactional(readOnly = true)
    public InvoiceResponse getByInvoiceNumber(String invoiceNumber, UserPrincipal principal) {
        Invoice invoice = invoiceRepository.findByInvoiceNumber(invoiceNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found: " + invoiceNumber));
        assertReadable(invoice, principal);
        return invoiceMapper.toResponse(invoice);
    }

    @Override
    @Transactional(readOnly = true)
    public InvoiceResponse getByBookingId(Long bookingId, UserPrincipal principal) {
        Invoice invoice = invoiceRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("No invoice found for booking id: " + bookingId));
        assertReadable(invoice, principal);
        return invoiceMapper.toResponse(invoice);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InvoiceSummaryResponse> listForUser(Long userId, Pageable pageable) {
        return invoiceRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable)
                .map(invoiceMapper::toSummaryResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InvoiceSummaryResponse> search(InvoiceStatus status, Long hotelId, Long userId,
            String bookingCode, String invoiceNumber, LocalDate fromDate, LocalDate toDate, Pageable pageable) {
        return invoiceRepository
                .search(status, hotelId, userId, blankToNull(bookingCode), blankToNull(invoiceNumber),
                        fromDate, toDate, pageable)
                .map(invoiceMapper::toSummaryResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InvoiceEventResponse> getHistory(Long invoiceId) {
        requireInvoice(invoiceId);
        return invoiceEventRepository.findByInvoiceIdOrderByCreatedAtAsc(invoiceId).stream()
                .map(invoiceMapper::toEventResponse)
                .toList();
    }

    /**
     * PDF is rendered on demand from the immutable snapshot. Nothing is written
     * back to storage — regenerating tomorrow yields the same figures.
     */
    @Override
    @Transactional(readOnly = true)
    public InvoicePdfFile getPdf(Long invoiceId, UserPrincipal principal) {
        Invoice invoice = requireInvoice(invoiceId);
        assertReadable(invoice, principal);
        return toPdfFile(invoice);
    }

    /** Same render, for service-to-service callers that already authenticated via internal token. */
    @Override
    @Transactional(readOnly = true)
    public InvoicePdfFile getPdfInternal(Long invoiceId) {
        return toPdfFile(requireInvoice(invoiceId));
    }

    @Override
    @Transactional
    public InvoiceResponse voidInvoice(Long invoiceId, String reason) {
        Invoice invoice = requireInvoice(invoiceId);

        if (invoice.getStatus() != InvoiceStatus.ISSUED) {
            throw new BadRequestException(
                    "Only ISSUED invoices can be voided (current status: " + invoice.getStatus() + ")");
        }

        InvoiceStatus previous = invoice.getStatus();
        invoice.setStatus(InvoiceStatus.VOID);
        invoice.setVoidedAt(LocalDateTime.now());
        invoice.setVoidReason(reason);
        invoice = invoiceRepository.save(invoice);

        invoiceAuditRecorder.record(invoice, previous, "INVOICE_VOIDED", reason);
        invoiceEventPublisher.publish(EventType.INVOICE_VOIDED, invoice);

        log.info("[InvoiceService] Voided invoice {}: {}", invoice.getInvoiceNumber(), reason);
        return invoiceMapper.toResponse(invoice);
    }

    /**
     * Called when a refund settles. Absent or already-refunded invoices are a
     * no-op so a redelivered refund event stays harmless.
     */
    @Override
    @Transactional
    public Optional<Invoice> markRefundedByBookingId(Long bookingId, String reason) {
        Optional<Invoice> found = invoiceRepository.findByBookingId(bookingId);
        if (found.isEmpty()) {
            log.info("[InvoiceService] Refund for booking {} has no invoice to update", bookingId);
            return Optional.empty();
        }

        Invoice invoice = found.get();
        if (invoice.getStatus() == InvoiceStatus.REFUNDED) {
            return found;
        }
        if (invoice.getStatus() == InvoiceStatus.VOID) {
            log.info("[InvoiceService] Skipping refund mark for voided invoice {}", invoice.getInvoiceNumber());
            return found;
        }
        if (invoice.getStatus() != InvoiceStatus.ISSUED) {
            log.info("[InvoiceService] Skipping refund mark for invoice {} in status {}",
                    invoice.getInvoiceNumber(), invoice.getStatus());
            return found;
        }

        InvoiceStatus previous = invoice.getStatus();
        invoice.setStatus(InvoiceStatus.REFUNDED);
        invoice.setRefundedAt(LocalDateTime.now());
        invoice = invoiceRepository.save(invoice);

        invoiceAuditRecorder.record(invoice, previous, "INVOICE_REFUNDED", reason);
        invoiceEventPublisher.publish(EventType.INVOICE_REFUNDED, invoice);

        log.info("[InvoiceService] Marked invoice {} as refunded", invoice.getInvoiceNumber());
        return Optional.of(invoice);
    }

    /**
     * Re-emits the issued event so notification-service delivers the invoice to
     * the customer again. The document itself is untouched.
     */
    @Override
    @Transactional
    public InvoiceResponse resend(Long invoiceId) {
        Invoice invoice = requireInvoice(invoiceId);

        if (invoice.getStatus() != InvoiceStatus.ISSUED) {
            throw new BadRequestException(
                    "Only ISSUED invoices can be re-sent (current status: " + invoice.getStatus() + ")");
        }

        invoiceAuditRecorder.record(invoice, invoice.getStatus(), "INVOICE_RESENT",
                "Invoice re-sent to " + invoice.getCustomerEmail());
        invoiceEventPublisher.publish(EventType.INVOICE_ISSUED, invoice);

        log.info("[InvoiceService] Re-sent invoice {}", invoice.getInvoiceNumber());
        return invoiceMapper.toResponse(invoice);
    }

    private InvoicePdfFile toPdfFile(Invoice invoice) {
        // Touch the collection while the session is open.
        invoice.getItems().size();
        return new InvoicePdfFile(invoice.getInvoiceNumber(), invoicePdfGenerator.generate(invoice));
    }

    private Invoice requireInvoice(Long invoiceId) {
        return invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found with id: " + invoiceId));
    }

    private void assertReadable(Invoice invoice, UserPrincipal principal) {
        if (principal == null) {
            throw new AccessDeniedException("Authentication is required to read an invoice");
        }
        if (ROLE_ADMIN.equalsIgnoreCase(principal.getRole())) {
            return;
        }
        if (!invoice.getUserId().equals(principal.getUserId())) {
            throw new AccessDeniedException("Invoice " + invoice.getInvoiceNumber() + " belongs to another user");
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}

package com.roomly.invoice.controller.internal;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.roomly.invoice.dto.response.InvoiceResponse;
import com.roomly.invoice.mapper.InvoiceMapper;
import com.roomly.invoice.service.InvoiceGenerationService;
import com.roomly.invoice.service.InvoicePdfFile;
import com.roomly.invoice.service.InvoiceService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Manual generation hooks. The normal path is the PAYMENT_SUCCESS event; these
 * exist so an invoice missed during an outage can be replayed without touching
 * the broker. Both are idempotent and return the existing invoice if one was
 * already issued for the booking.
 */
@Slf4j
@RestController
@RequestMapping("/api/internal/invoices")
@RequiredArgsConstructor
public class InvoiceInternalController {

    private final InvoiceGenerationService invoiceGenerationService;
    private final InvoiceService invoiceService;
    private final InvoiceMapper invoiceMapper;

    @PostMapping("/from-payment/{paymentId}")
    public ResponseEntity<InvoiceResponse> generateFromPayment(@PathVariable Long paymentId) {
        log.info("[InvoiceInternalController] Internal REST request to generate invoice from payment ID: {}", paymentId);
        InvoiceResponse response = invoiceMapper.toResponse(invoiceGenerationService.generateFromPayment(paymentId));
        log.info("[InvoiceInternalController] Successfully generated invoice from payment ID: {}", paymentId);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/from-booking/{bookingId}")
    public ResponseEntity<InvoiceResponse> generateFromBooking(@PathVariable Long bookingId) {
        log.info("[InvoiceInternalController] Internal REST request to generate invoice from booking ID: {}", bookingId);
        InvoiceResponse response = invoiceMapper.toResponse(invoiceGenerationService.generateFromBooking(bookingId));
        log.info("[InvoiceInternalController] Successfully generated invoice from booking ID: {}", bookingId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> downloadPdf(@PathVariable Long id) {
        log.info("[InvoiceInternalController] Internal REST request to download PDF for invoice ID: {}", id);
        InvoicePdfFile pdf = invoiceService.getPdfInternal(id);
        log.info("[InvoiceInternalController] Successfully generated internal PDF for invoice ID: {}", id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + pdf.invoiceNumber() + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(pdf.content().length)
                .body(pdf.content());
    }
}

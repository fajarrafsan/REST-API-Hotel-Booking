package com.roomly.invoice.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.common.security.jwt.UserPrincipal;
import com.roomly.invoice.dto.response.InvoiceResponse;
import com.roomly.invoice.dto.response.InvoiceSummaryResponse;
import com.roomly.invoice.service.InvoicePdfFile;
import com.roomly.invoice.service.InvoiceService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Customer-facing reads. Every lookup is checked against the JWT, so a guest
 * who guesses another invoice's id or number still gets a 403.
 */
@Slf4j
@RestController
@RequestMapping("/api/invoices")
@RequiredArgsConstructor
public class InvoiceController {

    private final InvoiceService invoiceService;

    @GetMapping
    public ResponseEntity<Page<InvoiceSummaryResponse>> listMine(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        log.info("[InvoiceController] REST request to list invoices for user: {}", principal.getUserId());
        Pageable pageable = PageRequest.of(page, size);
        Page<InvoiceSummaryResponse> response = invoiceService.listForUser(principal.getUserId(), pageable);
        log.info("[InvoiceController] Successfully retrieved {} invoices for user: {}", response.getNumberOfElements(), principal.getUserId());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<InvoiceResponse> getById(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        log.info("[InvoiceController] REST request to get invoice ID: {} for user: {}", id, principal.getUserId());
        InvoiceResponse response = invoiceService.getById(id, principal);
        log.info("[InvoiceController] Successfully retrieved invoice ID: {}", id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/code/{invoiceNumber}")
    public ResponseEntity<InvoiceResponse> getByInvoiceNumber(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String invoiceNumber) {
        log.info("[InvoiceController] REST request to get invoice by number: {} for user: {}", invoiceNumber, principal.getUserId());
        InvoiceResponse response = invoiceService.getByInvoiceNumber(invoiceNumber, principal);
        log.info("[InvoiceController] Successfully retrieved invoice number: {}", invoiceNumber);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/booking/{bookingId}")
    public ResponseEntity<InvoiceResponse> getByBookingId(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long bookingId) {
        log.info("[InvoiceController] REST request to get invoice by booking ID: {} for user: {}", bookingId, principal.getUserId());
        InvoiceResponse response = invoiceService.getByBookingId(bookingId, principal);
        log.info("[InvoiceController] Successfully retrieved invoice for booking ID: {}", bookingId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> downloadPdf(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        log.info("[InvoiceController] REST request to download PDF for invoice ID: {} for user: {}", id, principal.getUserId());
        InvoicePdfFile pdf = invoiceService.getPdf(id, principal);
        log.info("[InvoiceController] Successfully generated PDF for invoice ID: {}", id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + pdf.invoiceNumber() + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(pdf.content().length)
                .body(pdf.content());
    }
}

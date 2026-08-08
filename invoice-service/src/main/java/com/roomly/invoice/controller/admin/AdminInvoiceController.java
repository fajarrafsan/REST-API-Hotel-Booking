package com.roomly.invoice.controller.admin;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.common.security.jwt.UserPrincipal;
import com.roomly.invoice.dto.request.VoidInvoiceRequest;
import com.roomly.invoice.dto.response.InvoiceEventResponse;
import com.roomly.invoice.dto.response.InvoiceResponse;
import com.roomly.invoice.dto.response.InvoiceSummaryResponse;
import com.roomly.invoice.model.InvoiceStatus;
import com.roomly.invoice.service.InvoicePdfFile;
import com.roomly.invoice.service.InvoiceService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/admin/invoices")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminInvoiceController {

    private final InvoiceService invoiceService;

    @GetMapping
    public ResponseEntity<Page<InvoiceSummaryResponse>> search(
            @RequestParam(required = false) InvoiceStatus status,
            @RequestParam(required = false) Long hotelId,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String bookingCode,
            @RequestParam(required = false) String invoiceNumber,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        log.info("[AdminInvoiceController] REST request to search invoices with filters");
        Pageable pageable = PageRequest.of(page, size);
        Page<InvoiceSummaryResponse> response = invoiceService.search(
                status, hotelId, userId, bookingCode, invoiceNumber, fromDate, toDate, pageable);
        log.info("[AdminInvoiceController] Successfully retrieved {} invoices", response.getNumberOfElements());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<InvoiceResponse> getById(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        log.info("[AdminInvoiceController] REST request to get invoice ID: {}", id);
        InvoiceResponse response = invoiceService.getById(id, principal);
        log.info("[AdminInvoiceController] Successfully retrieved invoice ID: {}", id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<List<InvoiceEventResponse>> getHistory(@PathVariable Long id) {
        log.info("[AdminInvoiceController] REST request to get history for invoice ID: {}", id);
        List<InvoiceEventResponse> response = invoiceService.getHistory(id);
        log.info("[AdminInvoiceController] Successfully retrieved {} history events for invoice ID: {}", response.size(), id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> downloadPdf(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        log.info("[AdminInvoiceController] REST request to download PDF for invoice ID: {}", id);
        InvoicePdfFile pdf = invoiceService.getPdf(id, principal);
        log.info("[AdminInvoiceController] Successfully generated PDF for invoice ID: {}", id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + pdf.invoiceNumber() + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(pdf.content().length)
                .body(pdf.content());
    }

    @PostMapping("/{id}/void")
    public ResponseEntity<InvoiceResponse> voidInvoice(
            @PathVariable Long id,
            @Valid @RequestBody VoidInvoiceRequest request) {
        log.info("[AdminInvoiceController] REST request to void invoice ID: {}", id);
        InvoiceResponse response = invoiceService.voidInvoice(id, request.getReason());
        log.info("[AdminInvoiceController] Successfully voided invoice ID: {}", id);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/resend")
    public ResponseEntity<InvoiceResponse> resend(@PathVariable Long id) {
        log.info("[AdminInvoiceController] REST request to resend invoice ID: {}", id);
        InvoiceResponse response = invoiceService.resend(id);
        log.info("[AdminInvoiceController] Successfully resent invoice ID: {}", id);
        return ResponseEntity.ok(response);
    }
}

package com.roomly.invoice.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.common.security.jwt.UserPrincipal;
import com.roomly.invoice.dto.response.InvoiceEventResponse;
import com.roomly.invoice.dto.response.InvoiceResponse;
import com.roomly.invoice.dto.response.InvoiceSummaryResponse;
import com.roomly.invoice.model.Invoice;
import com.roomly.invoice.model.InvoiceStatus;

public interface InvoiceService {

    InvoiceResponse getById(Long invoiceId, UserPrincipal principal);

    InvoiceResponse getByInvoiceNumber(String invoiceNumber, UserPrincipal principal);

    InvoiceResponse getByBookingId(Long bookingId, UserPrincipal principal);

    Page<InvoiceSummaryResponse> listForUser(Long userId, Pageable pageable);

    Page<InvoiceSummaryResponse> search(
            InvoiceStatus status,
            Long hotelId,
            Long userId,
            String bookingCode,
            String invoiceNumber,
            LocalDate fromDate,
            LocalDate toDate,
            Pageable pageable);

    List<InvoiceEventResponse> getHistory(Long invoiceId);

    InvoicePdfFile getPdf(Long invoiceId, UserPrincipal principal);

    InvoicePdfFile getPdfInternal(Long invoiceId);

    InvoiceResponse voidInvoice(Long invoiceId, String reason);

    Optional<Invoice> markRefundedByBookingId(Long bookingId, String reason);

    InvoiceResponse resend(Long invoiceId);
}

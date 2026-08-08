package com.roomly.invoice.service;

import com.roomly.invoice.model.Invoice;

public interface InvoiceGenerationService {

    Invoice generateFromPayment(Long paymentId);

    Invoice generateFromBooking(Long bookingId);
}

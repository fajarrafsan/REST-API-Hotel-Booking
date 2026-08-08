package com.roomly.invoice.model;

public enum InvoiceStatus {

    /** Reserved for invoices built but not yet finalised; never persisted by the automatic flow. */
    DRAFT,

    /** Finalised document. Amounts and line items must never change from here on. */
    ISSUED,

    /** Cancelled by staff; the document stays on record but no longer represents a payable amount. */
    VOID,

    /** The underlying payment was refunded. */
    REFUNDED
}

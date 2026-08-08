package com.roomly.invoice.service;

public record InvoicePdfFile(String invoiceNumber, byte[] content) {
}

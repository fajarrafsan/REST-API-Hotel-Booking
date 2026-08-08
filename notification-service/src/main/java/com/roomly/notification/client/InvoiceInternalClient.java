package com.roomly.notification.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "invoice-service", path = "/api/internal/invoices")
public interface InvoiceInternalClient {

    @GetMapping("/{id}/pdf")
    ResponseEntity<byte[]> downloadPdf(@PathVariable("id") Long id);
}

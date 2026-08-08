package com.roomly.invoice.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.roomly.invoice.model.InvoiceEvent;

public interface InvoiceEventRepository extends JpaRepository<InvoiceEvent, Long> {

    List<InvoiceEvent> findByInvoiceIdOrderByCreatedAtAsc(Long invoiceId);
}

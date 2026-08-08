package com.roomly.invoice.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.roomly.invoice.config.InvoiceProperties;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;

/**
 * Produces numbers like {@code INV-20260807-0001}: unique, ordered, and
 * restarting each day so staff can read a date straight off the document.
 *
 * <p>The counter is bumped with a single atomic upsert and in its own
 * transaction, so two instances issuing invoices at the same moment can never
 * claim the same number, and a number is burned rather than reused if the
 * surrounding invoice transaction later rolls back.
 */
@Component
@RequiredArgsConstructor
public class InvoiceNumberGenerator {

    private static final DateTimeFormatter PERIOD_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private static final String NEXT_NUMBER_SQL = """
            INSERT INTO invoice_number_sequences (period, last_number)
            VALUES (:period, 1)
            ON CONFLICT (period) DO UPDATE
                SET last_number = invoice_number_sequences.last_number + 1
            RETURNING last_number
            """;

    private final InvoiceProperties invoiceProperties;

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public String next(LocalDate invoiceDate) {
        String period = invoiceDate.format(PERIOD_FORMAT);

        Number sequence = (Number) entityManager.createNativeQuery(NEXT_NUMBER_SQL)
                .setParameter("period", period)
                .getSingleResult();

        String padded = String.format("%0" + invoiceProperties.getNumberPadding() + "d", sequence.longValue());
        return "%s-%s-%s".formatted(invoiceProperties.getNumberPrefix(), period, padded);
    }
}

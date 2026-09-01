package com.roomly.invoice.repository;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.roomly.invoice.model.Invoice;
import com.roomly.invoice.model.InvoiceStatus;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

        Optional<Invoice> findByInvoiceNumber(String invoiceNumber);

        Optional<Invoice> findByBookingId(Long bookingId);

        Optional<Invoice> findByPaymentId(Long paymentId);

        boolean existsByBookingId(Long bookingId);

        Page<Invoice> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

        @Query("""
            SELECT i FROM Invoice i
            WHERE (cast(:status as string) IS NULL OR i.status = :status)
              AND (:hotelId IS NULL OR i.hotelId = :hotelId)
              AND (:userId IS NULL OR i.userId = :userId)
              AND (cast(:bookingCode as string) IS NULL OR LOWER(i.bookingCode) LIKE LOWER(CONCAT('%', cast(:bookingCode as string), '%')))
              AND (cast(:invoiceNumber as string) IS NULL OR LOWER(i.invoiceNumber) LIKE LOWER(CONCAT('%', cast(:invoiceNumber as string), '%')))
              AND (cast(:fromDate as string) IS NULL OR i.invoiceDate >= :fromDate)
              AND (cast(:toDate as string) IS NULL OR i.invoiceDate <= :toDate)
            ORDER BY i.createdAt DESC
            """)
        Page<Invoice> search(
                        @Param("status") InvoiceStatus status,
                        @Param("hotelId") Long hotelId,
                        @Param("userId") Long userId,
                        @Param("bookingCode") String bookingCode,
                        @Param("invoiceNumber") String invoiceNumber,
                        @Param("fromDate") LocalDate fromDate,
                        @Param("toDate") LocalDate toDate,
                        Pageable pageable);
}

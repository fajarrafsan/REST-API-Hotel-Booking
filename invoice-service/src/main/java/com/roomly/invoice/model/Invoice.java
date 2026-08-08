package com.roomly.invoice.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A frozen copy of what the guest was charged, not a view over live booking or
 * room data. Every column describing the transaction is {@code updatable =
 * false} so a later price change — or a careless setter — can never rewrite a
 * document that has already been handed to a customer. Only the status and its
 * lifecycle timestamps may still move.
 */
@Entity
@Table(name = "invoices", uniqueConstraints = {
        @UniqueConstraint(name = "uk_invoices_invoice_number", columnNames = "invoice_number"),
        @UniqueConstraint(name = "uk_invoices_booking_id", columnNames = "booking_id")
}, indexes = {
        @Index(name = "idx_invoices_user_id", columnList = "user_id"),
        @Index(name = "idx_invoices_hotel_id", columnList = "hotel_id"),
        @Index(name = "idx_invoices_payment_id", columnList = "payment_id"),
        @Index(name = "idx_invoices_booking_code", columnList = "booking_code"),
        @Index(name = "idx_invoices_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "invoice_number", nullable = false, length = 50, updatable = false)
    private String invoiceNumber;

    @Column(name = "booking_id", nullable = false, updatable = false)
    private Long bookingId;

    @Column(name = "booking_code", nullable = false, length = 50, updatable = false)
    private String bookingCode;

    @Column(name = "payment_id", updatable = false)
    private Long paymentId;

    @Column(name = "payment_code", length = 50, updatable = false)
    private String paymentCode;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "hotel_id", nullable = false, updatable = false)
    private Long hotelId;

    @Column(name = "room_id", nullable = false, updatable = false)
    private Long roomId;

    @Column(name = "customer_name", length = 150, updatable = false)
    private String customerName;

    @Column(name = "customer_email", length = 150, updatable = false)
    private String customerEmail;

    @Column(name = "hotel_name", length = 200, updatable = false)
    private String hotelName;

    @Column(name = "room_name", length = 200, updatable = false)
    private String roomName;

    @Column(name = "invoice_date", nullable = false, updatable = false)
    private LocalDate invoiceDate;

    @Column(name = "check_in_date", nullable = false, updatable = false)
    private LocalDate checkInDate;

    @Column(name = "check_out_date", nullable = false, updatable = false)
    private LocalDate checkOutDate;

    @Column(name = "nights_count", nullable = false, updatable = false)
    private Integer nightsCount;

    @Column(name = "subtotal_amount", nullable = false, precision = 15, scale = 2, updatable = false)
    private BigDecimal subtotalAmount;

    @Column(name = "tax_amount", nullable = false, precision = 15, scale = 2, updatable = false)
    private BigDecimal taxAmount;

    @Column(name = "service_fee_amount", nullable = false, precision = 15, scale = 2, updatable = false)
    private BigDecimal serviceFeeAmount;

    @Column(name = "discount_amount", nullable = false, precision = 15, scale = 2, updatable = false)
    private BigDecimal discountAmount;

    @Column(name = "total_amount", nullable = false, precision = 15, scale = 2, updatable = false)
    private BigDecimal totalAmount;

    @Column(nullable = false, length = 3, updatable = false)
    private String currency;

    @Column(name = "payment_method", length = 50, updatable = false)
    private String paymentMethod;

    @Column(name = "paid_at", updatable = false)
    private LocalDateTime paidAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvoiceStatus status;

    @Column(name = "issued_at")
    private LocalDateTime issuedAt;

    @Column(name = "voided_at")
    private LocalDateTime voidedAt;

    @Column(name = "void_reason", length = 500)
    private String voidReason;

    @Column(name = "refunded_at")
    private LocalDateTime refundedAt;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC, id ASC")
    @Builder.Default
    private List<InvoiceItem> items = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public void addItem(InvoiceItem item) {
        item.setInvoice(this);
        items.add(item);
    }
}

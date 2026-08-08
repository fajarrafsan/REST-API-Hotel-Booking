package com.payment_service.payment.models;

import java.math.BigDecimal;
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
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "payments", uniqueConstraints = {
                @UniqueConstraint(name = "uk_payments_booking_id", columnNames = "booking_id"),
                @UniqueConstraint(name = "uk_payments_order_id", columnNames = "order_id"),
                @UniqueConstraint(name = "uk_payments_payment_code", columnNames = "payment_code")
}, indexes = {
                @Index(name = "idx_payments_booking_id", columnList = "booking_id"),
                @Index(name = "idx_payments_order_id", columnList = "order_id"),
                @Index(name = "idx_payments_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payment {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "payment_code", nullable = false, length = 50)
        private String paymentCode;

        @Column(name = "booking_id", nullable = false)
        private Long bookingId;

        @Column(name = "booking_code", nullable = false, length = 50)
        private String bookingCode;

        @Column(name = "user_id", nullable = false)
        private Long userId;

        @Column(name = "hotel_id", nullable = false)
        private Long hotelId;

        @Column(name = "room_id", nullable = false)
        private Long roomId;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 30)
        private GatewayType gateway;

        @Column(name = "payment_method", length = 50)
        private String paymentMethod;

        @Column(nullable = false, precision = 15, scale = 2)
        private BigDecimal amount;

        @Column(nullable = false, length = 3)
        private String currency;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 30)
        private PaymentStatus status;

        @Column(name = "transaction_id", length = 100)
        private String transactionId;

        @Column(name = "order_id", nullable = false, length = 100)
        private String orderId;

        @Column(name = "snap_token", length = 255)
        private String snapToken;

        @Column(name = "redirect_url", columnDefinition = "TEXT")
        private String redirectUrl;

        @Column(name = "paid_at")
        private LocalDateTime paidAt;

        @Column(name = "expired_at")
        private LocalDateTime expiredAt;

        @Column(name = "cancelled_at")
        private LocalDateTime cancelledAt;

        @Column(name = "refunded_at")
        private LocalDateTime refundedAt;

        @Column(name = "failure_reason", length = 500)
        private String failureReason;

        @Column(name = "raw_request", columnDefinition = "TEXT")
        private String rawRequest;

        @Column(name = "raw_response", columnDefinition = "TEXT")
        private String rawResponse;

        @Version
        @Column(name = "version")
        private Long version;

        @OneToMany(mappedBy = "payment", cascade = CascadeType.ALL, orphanRemoval = true)
        @Builder.Default
        private List<PaymentEvent> events = new ArrayList<>();

        @CreationTimestamp
        @Column(name = "created_at")
        private LocalDateTime createdAt;

        @UpdateTimestamp
        @Column(name = "updated_at")
        private LocalDateTime updatedAt;
}

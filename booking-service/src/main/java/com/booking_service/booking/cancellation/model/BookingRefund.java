package com.booking_service.booking.cancellation.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.booking_service.booking.model.Booking;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(
        name = "booking_refunds",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_booking_refunds_refund_code", columnNames = "refund_code"),
                @UniqueConstraint(name = "uk_booking_refunds_cancellation_id", columnNames = "cancellation_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingRefund {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "cancellation_id",
            nullable = false,
            unique = true,
            foreignKey = @ForeignKey(name = "fk_booking_refunds_cancellations")
    )
    private BookingCancellation cancellation;

    @Column(name = "payment_id", nullable = false)
    private Long paymentId;

    @Column(name = "refund_code", nullable = false, unique = true, length = 50)
    private String refundCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RefundGateway gateway;

    @Column(name = "refund_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal refundAmount;

    @Column(name = "refund_reason", length = 500)
    private String refundReason;

    @Column(name = "gateway_refund_id", length = 100)
    private String gatewayRefundId;

    @Column(name = "gateway_order_id", length = 100)
    private String gatewayOrderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private RefundStatus status = RefundStatus.PENDING;

    @Column(name = "requested_at")
    private LocalDateTime requestedAt;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    @Column(name = "failed_at")
    private LocalDateTime failedAt;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Column(name = "raw_request", columnDefinition = "TEXT")
    private String rawRequest;

    @Column(name = "raw_response", columnDefinition = "TEXT")
    private String rawResponse;

    @CreationTimestamp
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}

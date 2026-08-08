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
        name = "booking_cancellations",
        uniqueConstraints = @UniqueConstraint(name = "uk_booking_cancellations_booking_id", columnNames = "booking_id")
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingCancellation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "booking_id",
            nullable = false,
            unique = true,
            foreignKey = @ForeignKey(name = "fk_booking_cancellations_bookings")
    )
    private Booking booking;

    @Column(name = "payment_id")
    private Long paymentId;

    @Column(name = "cancelled_by_user_id", nullable = false)
    private Long cancelledByUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "cancelled_by_role", nullable = false, length = 30)
    private CancelledByRole cancelledByRole;

    @Enumerated(EnumType.STRING)
    @Column(name = "cancellation_type", nullable = false, length = 50)
    private CancellationType cancellationType;

    @Column(name = "cancellation_reason", length = 500)
    private String cancellationReason;

    @Column(name = "cancellation_policy_snapshot", columnDefinition = "TEXT")
    private String cancellationPolicySnapshot;

    @Column(nullable = false)
    private Boolean refundable;

    @Column(name = "cancellation_fee_amount", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal cancellationFeeAmount = BigDecimal.ZERO;

    @Column(name = "refund_amount", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal refundAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "refund_status", nullable = false, length = 30)
    @Builder.Default
    private RefundStatus refundStatus = RefundStatus.NOT_REQUIRED;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private CancellationStatus status = CancellationStatus.REQUESTED;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @OneToOne(mappedBy = "cancellation", fetch = FetchType.LAZY)
    private BookingRefund refund;

    @CreationTimestamp
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}

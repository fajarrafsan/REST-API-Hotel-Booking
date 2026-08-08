package com.booking_service.booking.model;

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
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "bookings", indexes = {
                @Index(name = "idx_bookings_user_id", columnList = "user_id"),
                @Index(name = "idx_bookings_room_id", columnList = "room_id"),
                @Index(name = "idx_bookings_code", columnList = "booking_code")
}, uniqueConstraints = @UniqueConstraint(name = "uk_bookings_booking_code", columnNames = "booking_code"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Booking {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "booking_code", nullable = false, length = 50, unique = true)
        private String bookingCode;

        @Column(name = "user_id", nullable = false)
        private Long userId;

        @Column(name = "hotel_id", nullable = false)
        private Long hotelId;

        @Column(name = "room_id", nullable = false)
        private Long roomId;

        @Column(name = "assigned_room_unit_id")
        private Long assignedRoomUnitId;

        @Column(name = "check_in_date", nullable = false)
        private LocalDate checkInDate;

        @Column(name = "check_out_date", nullable = false)
        private LocalDate checkOutDate;

        @Column(name = "adult_count", nullable = false)
        private Integer adultCount;

        @Column(name = "child_count", nullable = false)
        private Integer childCount;

        @Column(name = "nights_count", nullable = false)
        private Integer nightsCount;

        @Column(nullable = false, length = 3)
        private String currency;

        @Column(name = "subtotal_amount", nullable = false, precision = 15, scale = 2)
        private BigDecimal subtotalAmount;

        @Column(name = "tax_amount", nullable = false, precision = 15, scale = 2)
        private BigDecimal taxAmount;

        @Column(name = "service_fee_amount", nullable = false, precision = 15, scale = 2)
        private BigDecimal serviceFeeAmount;

        @Column(name = "discount_amount", nullable = false, precision = 15, scale = 2)
        private BigDecimal discountAmount;

        @Column(name = "total_amount", nullable = false, precision = 15, scale = 2)
        private BigDecimal totalAmount;

        @Column(name = "special_request", columnDefinition = "TEXT")
        private String specialRequest;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 30)
        private BookingStatus status;

        @Enumerated(EnumType.STRING)
        @Column(name = "payment_status", nullable = false, length = 30)
        private PaymentStatus paymentStatus;

        @Column(name = "hold_expires_at")
        private LocalDateTime holdExpiresAt;

        @Column(name = "confirmed_at")
        private LocalDateTime confirmedAt;

        @Column(name = "cancelled_at")
        private LocalDateTime cancelledAt;

        @Column(name = "checked_in_at")
        private LocalDateTime checkedInAt;

        @Column(name = "checked_out_at")
        private LocalDateTime checkedOutAt;

        /** JSON snapshot of the room REFUND policy at create time. */
        @Column(name = "cancellation_policy_snapshot", columnDefinition = "TEXT")
        private String cancellationPolicySnapshot;

        @Column(name = "policy_refundable")
        private Boolean policyRefundable;

        @Column(name = "policy_free_cancel_days")
        private Integer policyFreeCancelDays;

        @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true)
        @Builder.Default
        private List<BookingGuest> guests = new ArrayList<>();

        @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true)
        @Builder.Default
        private List<BookingNight> nights = new ArrayList<>();

        @CreationTimestamp
        @Column(name = "created_at")
        private LocalDateTime createdAt;

        @UpdateTimestamp
        @Column(name = "updated_at")
        private LocalDateTime updatedAt;
}

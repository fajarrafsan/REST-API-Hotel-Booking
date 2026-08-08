package com.booking_service.booking.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "booking_nights", uniqueConstraints = @UniqueConstraint(columnNames = { "booking_id", "stay_date" }))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingNight {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @ManyToOne(fetch = FetchType.LAZY, optional = false)
        @JoinColumn(name = "booking_id", nullable = false, foreignKey = @ForeignKey(name = "fk_booking_nights_bookings"))
        private Booking booking;

        @Column(name = "stay_date", nullable = false)
        private LocalDate stayDate;

        @Column(name = "room_price_id")
        private Long roomPriceId;

        @Column(name = "room_availability_id")
        private Long roomAvailabilityId;

        @Column(name = "price_per_night", nullable = false, precision = 15, scale = 2)
        private BigDecimal pricePerNight;

        @Column(name = "availability_status_snapshot", nullable = false, length = 50)
        private String availabilityStatusSnapshot;

        @CreationTimestamp
        @Column(name = "created_at")
        private LocalDateTime createdAt;
}
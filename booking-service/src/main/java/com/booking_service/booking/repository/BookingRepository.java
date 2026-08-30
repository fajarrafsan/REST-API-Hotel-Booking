package com.booking_service.booking.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import com.booking_service.booking.model.Booking;
import com.booking_service.booking.model.BookingStatus;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    Optional<Booking> findByBookingCode(String bookingCode);

    boolean existsByBookingCode(String bookingCode);

    List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Booking> findByStatusOrderByCreatedAtDesc(BookingStatus status);

    List<Booking> findAllByOrderByCreatedAtDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Booking b WHERE b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Long id);

    @Transactional
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({
            @QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000")
    })
    @Query("SELECT b FROM Booking b WHERE b.status IN :statuses AND b.holdExpiresAt < :now")
    List<Booking> findExpiredBookings(
            @Param("statuses") List<BookingStatus> statuses,
            @Param("now") LocalDateTime now);

    @Query("SELECT b FROM Booking b WHERE b.checkInDate = :date AND b.status IN :statuses")
    List<Booking> findByCheckInDateAndStatusIn(
            @Param("date") LocalDate date,
            @Param("statuses") List<BookingStatus> statuses);

    @Query("SELECT b FROM Booking b WHERE b.checkOutDate = :date AND b.status IN :statuses")
    List<Booking> findByCheckOutDateAndStatusIn(
            @Param("date") LocalDate date,
            @Param("statuses") List<BookingStatus> statuses);

    @Query("SELECT b FROM Booking b WHERE b.status = :status AND b.checkOutDate < :today")
    List<Booking> findNoShowCandidates(
            @Param("status") BookingStatus status,
            @Param("today") LocalDate today);
}

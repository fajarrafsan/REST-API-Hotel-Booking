package com.booking_service.booking.cancellation.repository;

import com.booking_service.booking.cancellation.model.BookingCancellation;
import com.booking_service.booking.cancellation.model.CancellationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BookingCancellationRepository extends JpaRepository<BookingCancellation, Long> {

    Optional<BookingCancellation> findByBooking_Id(Long bookingId);

    boolean existsByBooking_Id(Long bookingId);

    List<BookingCancellation> findAllByOrderByCreatedAtDesc();

    List<BookingCancellation> findByStatusOrderByCreatedAtDesc(CancellationStatus status);
}
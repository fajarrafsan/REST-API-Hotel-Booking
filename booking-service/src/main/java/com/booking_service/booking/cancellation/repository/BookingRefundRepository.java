package com.booking_service.booking.cancellation.repository;

import com.booking_service.booking.cancellation.model.BookingRefund;
import com.booking_service.booking.cancellation.model.RefundStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BookingRefundRepository extends JpaRepository<BookingRefund, Long> {

    Optional<BookingRefund> findByRefundCode(String refundCode);

    Optional<BookingRefund> findByCancellation_Id(Long cancellationId);

    boolean existsByCancellation_Id(Long cancellationId);

    List<BookingRefund> findAllByOrderByCreatedAtDesc();

    List<BookingRefund> findByStatusOrderByCreatedAtDesc(RefundStatus status);
}
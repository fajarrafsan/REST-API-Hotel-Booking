package com.booking_service.booking.cancellation.mapper;

import com.booking_service.booking.cancellation.dto.response.BookingCancellationResponse;
import com.booking_service.booking.cancellation.model.BookingCancellation;
import org.springframework.stereotype.Component;

@Component
public class BookingCancellationMapper {

    private final BookingRefundMapper bookingRefundMapper;

    public BookingCancellationMapper(BookingRefundMapper bookingRefundMapper) {
        this.bookingRefundMapper = bookingRefundMapper;
    }

    public BookingCancellationResponse toResponse(BookingCancellation cancellation) {
        return BookingCancellationResponse.builder()
                .id(cancellation.getId())
                .bookingId(cancellation.getBooking().getId())
                .bookingCode(cancellation.getBooking().getBookingCode())
                .paymentId(cancellation.getPaymentId())
                .cancelledByUserId(cancellation.getCancelledByUserId())
                .cancelledByRole(cancellation.getCancelledByRole())
                .cancellationType(cancellation.getCancellationType())
                .cancellationReason(cancellation.getCancellationReason())
                .cancellationPolicySnapshot(cancellation.getCancellationPolicySnapshot())
                .refundable(cancellation.getRefundable())
                .cancellationFeeAmount(cancellation.getCancellationFeeAmount())
                .refundAmount(cancellation.getRefundAmount())
                .refundStatus(cancellation.getRefundStatus())
                .status(cancellation.getStatus())
                .cancelledAt(cancellation.getCancelledAt())
                .refund(cancellation.getRefund() != null ? bookingRefundMapper.toResponse(cancellation.getRefund()) : null)
                .createdAt(cancellation.getCreatedAt())
                .updatedAt(cancellation.getUpdatedAt())
                .build();
    }
}
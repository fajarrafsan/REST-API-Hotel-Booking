package com.booking_service.booking.cancellation.mapper;

import com.booking_service.booking.cancellation.dto.response.BookingRefundResponse;
import com.booking_service.booking.cancellation.model.BookingRefund;
import org.springframework.stereotype.Component;

@Component
public class BookingRefundMapper {

    public BookingRefundResponse toResponse(BookingRefund refund) {
        return BookingRefundResponse.builder()
                .id(refund.getId())
                .cancellationId(refund.getCancellation().getId())
                .bookingId(refund.getCancellation().getBooking().getId())
                .paymentId(refund.getPaymentId())
                .refundCode(refund.getRefundCode())
                .gateway(refund.getGateway())
                .refundAmount(refund.getRefundAmount())
                .refundReason(refund.getRefundReason())
                .gatewayRefundId(refund.getGatewayRefundId())
                .gatewayOrderId(refund.getGatewayOrderId())
                .status(refund.getStatus())
                .requestedAt(refund.getRequestedAt())
                .processedAt(refund.getProcessedAt())
                .failedAt(refund.getFailedAt())
                .failureReason(refund.getFailureReason())
                .createdAt(refund.getCreatedAt())
                .updatedAt(refund.getUpdatedAt())
                .build();
    }
}
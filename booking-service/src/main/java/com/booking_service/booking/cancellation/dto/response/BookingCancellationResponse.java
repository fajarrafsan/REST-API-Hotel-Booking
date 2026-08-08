package com.booking_service.booking.cancellation.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.booking_service.booking.cancellation.model.CancelledByRole;
import com.booking_service.booking.cancellation.model.CancellationStatus;
import com.booking_service.booking.cancellation.model.CancellationType;
import com.booking_service.booking.cancellation.model.RefundStatus;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingCancellationResponse {
    private Long id;
    private Long bookingId;
    private String bookingCode;
    private Long paymentId;

    private Long cancelledByUserId;
    private CancelledByRole cancelledByRole;
    private CancellationType cancellationType;
    private String cancellationReason;
    private String cancellationPolicySnapshot;

    private Boolean refundable;
    private BigDecimal cancellationFeeAmount;
    private BigDecimal refundAmount;

    private RefundStatus refundStatus;
    private CancellationStatus status;

    private LocalDateTime cancelledAt;
    private BookingRefundResponse refund;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
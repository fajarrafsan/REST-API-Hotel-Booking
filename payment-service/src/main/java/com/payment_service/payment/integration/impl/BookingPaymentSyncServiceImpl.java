package com.payment_service.payment.integration.impl;

import org.springframework.stereotype.Service;

import com.payment_service.client.BookingInternalClient;
import com.payment_service.client.dto.SyncBookingPaymentRequest;
import com.payment_service.payment.integration.BookingPaymentSyncService;
import com.payment_service.payment.models.Payment;
import com.payment_service.payment.models.PaymentStatus;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingPaymentSyncServiceImpl implements BookingPaymentSyncService {

    private final BookingInternalClient bookingInternalClient;

    @Override
    public void sync(Payment payment, PaymentStatus paymentStatus) {
        String resolvedBookingStatus = resolveBookingStatus(paymentStatus);
        
        log.info("[BookingPaymentSync] Syncing status to Booking Module. BookingId: {}, PaymentStatus: {} -> BookingStatus: {}",
                payment.getBookingId(), paymentStatus, resolvedBookingStatus);

        SyncBookingPaymentRequest request = SyncBookingPaymentRequest.builder()
                .paymentStatus(paymentStatus.name())
                .bookingStatus(resolvedBookingStatus)
                .paymentId(payment.getId())
                .paymentCode(payment.getPaymentCode())
                .orderId(payment.getOrderId())
                .paymentMethod(payment.getPaymentMethod())
                .failureReason(payment.getFailureReason())
                .paidAt(payment.getPaidAt())
                .expiredAt(payment.getExpiredAt())
                .cancelledAt(payment.getCancelledAt())
                .build();

        try {
            bookingInternalClient.syncPaymentStatus(payment.getBookingId(), request);
            log.info("[BookingPaymentSync] Successfully synced Booking ID: {} statuses", payment.getBookingId());
        } catch (Exception e) {
            log.error("[BookingPaymentSync] FATAL: Failed syncing booking-service statuses for Booking ID: {}!", 
                    payment.getBookingId(), e);
            throw e;
        }
    }

    private String resolveBookingStatus(PaymentStatus paymentStatus) {
        return switch (paymentStatus) {
            case PAID -> "CONFIRMED";
            case EXPIRED -> "EXPIRED";
            case CANCELLED -> "CANCELLED";
            case REFUNDED -> "CANCELLED";
            case FAILED, PENDING -> "WAITING_PAYMENT";
        };
    }
}

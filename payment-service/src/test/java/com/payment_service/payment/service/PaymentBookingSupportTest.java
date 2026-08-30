package com.payment_service.payment.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.Test;

import com.common.security.jwt.UserPrincipal;
import com.payment_service.client.BookingInternalClient;
import com.payment_service.client.dto.BookingSnapshotResponse;

class PaymentBookingSupportTest {

    private final PaymentBookingSupport support = new PaymentBookingSupport(mock(BookingInternalClient.class));

    @Test
    void customerCanRetryFailedPaymentWhileBookingWaitsForPayment() {
        UserPrincipal customer = new UserPrincipal(41L, "guest@example.com", "CUSTOMER", null);
        BookingSnapshotResponse booking = BookingSnapshotResponse.builder()
                .id(73L)
                .userId(41L)
                .status("WAITING_PAYMENT")
                .paymentStatus("FAILED")
                .build();

        assertDoesNotThrow(() -> support.authorizePaymentCreate(customer, booking));
    }
}

package com.booking_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.booking_service.client.dto.InternalPaymentResponse;
import com.booking_service.client.dto.PaymentActionResponse;
import com.booking_service.client.dto.RefundPaymentRequest;

@FeignClient(
        name = "payment-service",
        path = "/api/internal/payments"
)
public interface PaymentInternalClient {

    @GetMapping("/by-booking/{bookingId}")
    InternalPaymentResponse getByBookingId(@PathVariable("bookingId") Long bookingId);

    @PostMapping("/{paymentId}/cancel")
    PaymentActionResponse cancel(@PathVariable("paymentId") Long paymentId);

    @PostMapping("/{paymentId}/refund")
    PaymentActionResponse refund(
            @PathVariable("paymentId") Long paymentId,
            @RequestBody RefundPaymentRequest request
    );
}

package com.roomly.invoice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.roomly.invoice.client.dto.PaymentSnapshotResponse;

@FeignClient(name = "payment-service", path = "/api/internal/payments")
public interface PaymentInternalClient {

    @GetMapping("/{paymentId}")
    PaymentSnapshotResponse getPaymentById(@PathVariable("paymentId") Long paymentId);

    @GetMapping("/by-booking/{bookingId}")
    PaymentSnapshotResponse getPaymentByBookingId(@PathVariable("bookingId") Long bookingId);
}

package com.payment_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.payment_service.client.dto.BookingSnapshotResponse;
import com.payment_service.client.dto.SyncBookingPaymentRequest;

@FeignClient(
        name = "booking-service",
        url = "${booking-service.url}",
        path = "/api/internal/bookings"
)
public interface BookingInternalClient {

    @GetMapping("/{bookingId}")
    BookingSnapshotResponse getBookingById(@PathVariable("bookingId") Long bookingId);

    @PostMapping("/{bookingId}/payment-sync")
    void syncPaymentStatus(
            @PathVariable("bookingId") Long bookingId,
            @RequestBody SyncBookingPaymentRequest request
    );
}

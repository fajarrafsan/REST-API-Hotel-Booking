package com.roomly.invoice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.roomly.invoice.client.dto.BookingSnapshotResponse;

@FeignClient(name = "booking-service", path = "/api/internal/bookings")
public interface BookingInternalClient {

    @GetMapping("/{bookingId}")
    BookingSnapshotResponse getBookingById(@PathVariable("bookingId") Long bookingId);
}

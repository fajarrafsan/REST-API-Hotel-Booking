package com.booking_service.booking.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.booking_service.booking.service.BookingService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Marks paid CONFIRMED bookings that never checked in after check-out date as NO_SHOW.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BookingNoShowScheduler {

    private final BookingService bookingService;

    @Scheduled(cron = "${booking.noshow.cron:0 15 0 * * *}")
    public void markNoShows() {
        log.info("[NoShowScheduler] Running no-show sweep");
        bookingService.markNoShowBookings();
    }
}

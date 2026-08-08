package com.booking_service.booking.scheduler;

import java.time.LocalDate;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.booking_service.booking.model.Booking;
import com.booking_service.booking.model.BookingStatus;
import com.booking_service.booking.repository.BookingRepository;
import com.booking_service.event.BookingEventPublisher;
import com.common.messaging.EventType;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Reminders live here rather than in notification-service because booking-service
 * owns the stay dates; notification-service only reacts to events.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BookingReminderScheduler {

    private static final List<BookingStatus> UPCOMING_STATUSES = List.of(
            BookingStatus.CONFIRMED, BookingStatus.PENDING);
    private static final List<BookingStatus> IN_HOUSE_STATUSES = List.of(BookingStatus.CHECKED_IN);

    private final BookingRepository bookingRepository;
    private final BookingEventPublisher bookingEventPublisher;

    @Scheduled(cron = "${booking.reminder.checkin-cron:0 0 9 * * *}")
    @Transactional(readOnly = true)
    public void sendCheckInReminders() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        List<Booking> bookings = bookingRepository.findByCheckInDateAndStatusIn(tomorrow, UPCOMING_STATUSES);
        log.info("[ReminderScheduler] Sending {} check-in reminder(s) for {}", bookings.size(), tomorrow);
        bookings.forEach(booking -> bookingEventPublisher.publish(EventType.CHECKIN_REMINDER, booking));
    }

    @Scheduled(cron = "${booking.reminder.checkout-cron:0 0 7 * * *}")
    @Transactional(readOnly = true)
    public void sendCheckOutReminders() {
        LocalDate today = LocalDate.now();
        List<Booking> bookings = bookingRepository.findByCheckOutDateAndStatusIn(today, IN_HOUSE_STATUSES);
        log.info("[ReminderScheduler] Sending {} check-out reminder(s) for {}", bookings.size(), today);
        bookings.forEach(booking -> bookingEventPublisher.publish(EventType.CHECKOUT_REMINDER, booking));
    }
}

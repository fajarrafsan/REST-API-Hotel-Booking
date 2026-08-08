package com.booking_service.event;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.booking_service.booking.model.Booking;
import com.booking_service.booking.model.BookingGuest;
import com.booking_service.client.HotelClient;
import com.booking_service.client.RoomClient;
import com.booking_service.client.dto.HotelSummaryResponse;
import com.booking_service.client.dto.RoomSummaryResponse;
import com.common.messaging.DomainEvent;
import com.common.messaging.EventType;
import com.common.messaging.ReferenceType;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Events are handed to Spring rather than the broker directly, so the shared
 * {@code DomainEventPublisher} can hold them until the surrounding transaction
 * commits.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BookingEventPublisher {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale.ENGLISH);
    private static final String SOURCE = "booking-service";

    private final ApplicationEventPublisher applicationEventPublisher;
    private final HotelClient hotelClient;
    private final RoomClient roomClient;

    public void publish(EventType eventType, Booking booking) {
        DomainEvent event = DomainEvent.of(eventType, ReferenceType.BOOKING, booking.getId())
                .source(SOURCE)
                .recipientUserId(booking.getUserId())
                .recipientHotelId(booking.getHotelId())
                .data(toData(booking))
                .build();

        log.debug("[BookingEventPublisher] Queued {} for booking {}", eventType, booking.getBookingCode());
        applicationEventPublisher.publishEvent(event);
    }

    public void publishRefundEvent(
            EventType eventType,
            Booking booking,
            Long refundId,
            java.math.BigDecimal amount,
            String failureReason
    ) {
        Map<String, Object> data = toData(booking);
        data.put("amount", formatMoney(amount));
        data.put("refundId", refundId);
        if (failureReason != null) {
            data.put("failureReason", failureReason);
        }

        DomainEvent event = DomainEvent.of(
                        eventType,
                        ReferenceType.REFUND,
                        refundId != null ? refundId : booking.getId())
                .source(SOURCE)
                .recipientUserId(booking.getUserId())
                .recipientHotelId(booking.getHotelId())
                .data(data)
                .build();

        log.debug("[BookingEventPublisher] Queued {} for booking {}", eventType, booking.getBookingCode());
        applicationEventPublisher.publishEvent(event);
    }

    private Map<String, Object> toData(Booking booking) {
        Map<String, Object> data = new HashMap<>();
        data.put("bookingId", booking.getId());
        data.put("bookingCode", booking.getBookingCode());
        data.put("hotelId", booking.getHotelId());
        data.put("roomId", booking.getRoomId());
        data.put("assignedRoomUnitId", booking.getAssignedRoomUnitId());
        data.put("checkInDate", formatDate(booking.getCheckInDate()));
        data.put("checkOutDate", formatDate(booking.getCheckOutDate()));
        data.put("nightsCount", booking.getNightsCount());
        data.put("adultCount", booking.getAdultCount());
        data.put("childCount", booking.getChildCount());
        data.put("guestCountLabel", guestCountLabel(booking));
        data.put("currency", booking.getCurrency());
        data.put("subtotalAmount", formatMoney(booking.getSubtotalAmount()));
        data.put("taxAmount", formatMoney(booking.getTaxAmount()));
        data.put("serviceFeeAmount", formatMoney(booking.getServiceFeeAmount()));
        data.put("discountAmount", formatMoney(booking.getDiscountAmount()));
        data.put("totalAmount", formatMoney(booking.getTotalAmount()));
        data.put("status", booking.getStatus() != null ? booking.getStatus().name() : null);
        data.put("paymentStatus", booking.getPaymentStatus() != null ? booking.getPaymentStatus().name() : null);
        data.put("paymentStatusLabel", paymentStatusLabel(booking));
        data.put("holdExpiresAt", formatDateTime(booking.getHoldExpiresAt()));
        data.put("cancelledAt", formatDateTime(booking.getCancelledAt()));
        data.put("specialRequest", booking.getSpecialRequest() != null && !booking.getSpecialRequest().isBlank()
                ? booking.getSpecialRequest()
                : "-");

        enrichHotelAndRoom(booking, data);

        primaryGuest(booking).ifPresent(guest -> {
            data.put("guestName", guest.getFullName());
            data.put("guestEmail", guest.getEmail());
            data.put("guestPhone", guest.getPhone() != null && !guest.getPhone().isBlank()
                    ? guest.getPhone()
                    : "-");
        });
        return data;
    }

    private void enrichHotelAndRoom(Booking booking, Map<String, Object> data) {
        try {
            HotelSummaryResponse hotel = hotelClient.getHotelById(booking.getHotelId());
            if (hotel != null && hotel.getName() != null) {
                data.put("hotelName", hotel.getName());
            }
        } catch (Exception ex) {
            log.warn("[BookingEventPublisher] Hotel name lookup failed for hotel {}: {}",
                    booking.getHotelId(), ex.getMessage());
        }
        data.putIfAbsent("hotelName", "Hotel #" + booking.getHotelId());

        try {
            RoomSummaryResponse room = roomClient.getRoomById(booking.getRoomId()).getData();
            if (room != null && room.getRoomName() != null) {
                data.put("roomName", room.getRoomName());
            }
        } catch (Exception ex) {
            log.warn("[BookingEventPublisher] Room name lookup failed for room {}: {}",
                    booking.getRoomId(), ex.getMessage());
        }
        data.putIfAbsent("roomName", "Room #" + booking.getRoomId());
    }

    private String guestCountLabel(Booking booking) {
        int adults = booking.getAdultCount() != null ? booking.getAdultCount() : 0;
        int children = booking.getChildCount() != null ? booking.getChildCount() : 0;
        if (children > 0) {
            return adults + " adult(s), " + children + " child(ren)";
        }
        return adults + " adult(s)";
    }

    private String paymentStatusLabel(Booking booking) {
        if (booking.getPaymentStatus() == null) {
            return "-";
        }
        return switch (booking.getPaymentStatus()) {
            case UNPAID, PENDING -> "Not paid — no charge was made";
            case PAID -> "Paid";
            case REFUNDED -> "Refunded";
            case FAILED -> "Payment failed";
            case EXPIRED -> "Payment expired";
            case CANCELLED -> "Payment cancelled — no charge was made";
        };
    }

    private java.util.Optional<BookingGuest> primaryGuest(Booking booking) {
        if (booking.getGuests() == null || booking.getGuests().isEmpty()) {
            return java.util.Optional.empty();
        }
        return booking.getGuests().stream()
                .filter(guest -> Boolean.TRUE.equals(guest.getIsPrimaryGuest()))
                .findFirst()
                .or(() -> booking.getGuests().stream().findFirst());
    }

    private String formatDate(LocalDate value) {
        return value == null ? null : value.format(DATE);
    }

    private String formatDateTime(LocalDateTime value) {
        return value == null ? null : value.format(DATE_TIME);
    }

    private String formatMoney(BigDecimal amount) {
        if (amount == null) {
            return "0.00";
        }
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}

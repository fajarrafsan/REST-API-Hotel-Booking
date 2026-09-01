package com.booking_service.booking.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.booking_service.booking.dto.BookingResponse;
import com.booking_service.booking.model.Booking;
import com.booking_service.booking.model.BookingStatus;
import com.booking_service.client.dto.RoomSummaryResponse;

/**
 * {@code hotelName} used to be hardcoded to null, so every client — including
 * the front-desk check-in screen, which has no hotel catalogue of its own —
 * could only show "Hotel #8".
 */
class BookingResponseHotelNameTest {

    private final BookingMapper mapper = new BookingMapper();

    @Test
    void carriesTheResolvedHotelName() {
        BookingResponse response = mapper.toResponse(booking(), room(), "Maya Ubud Resort & Spa");

        assertThat(response.getHotelName()).isEqualTo("Maya Ubud Resort & Spa");
        assertThat(response.getRoomName()).isEqualTo("Standard Room");
    }

    @Test
    void leavesHotelNameNullWhenTheLookupFailed() {
        BookingResponse response = mapper.toResponse(booking(), room(), null);

        assertThat(response.getHotelName()).isNull();
        assertThat(response.getHotelId()).isEqualTo(8L);
    }

    private Booking booking() {
        Booking booking = new Booking();
        booking.setId(1L);
        booking.setBookingCode("BK-TEST-0001");
        booking.setHotelId(8L);
        booking.setRoomId(42L);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setCheckInDate(LocalDate.now());
        booking.setCheckOutDate(LocalDate.now().plusDays(1));
        booking.setGuests(List.of());
        booking.setNights(List.of());
        return booking;
    }

    private RoomSummaryResponse room() {
        RoomSummaryResponse room = new RoomSummaryResponse();
        room.setId(42L);
        room.setHotelId(8L);
        room.setRoomName("Standard Room");
        return room;
    }
}

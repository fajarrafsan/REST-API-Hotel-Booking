package com.booking_service.booking.mapper;

import org.springframework.stereotype.Component;

import com.booking_service.booking.dto.BookingGuestResponse;
import com.booking_service.booking.dto.BookingNightResponse;
import com.booking_service.booking.dto.BookingResponse;
import com.booking_service.booking.dto.CreateBookingGuestRequest;
import com.booking_service.booking.model.Booking;
import com.booking_service.booking.model.BookingGuest;
import com.booking_service.booking.model.BookingNight;
import com.booking_service.client.dto.RoomSummaryResponse;


@Component
public class BookingMapper {
    public BookingGuest toGuestEntity(Booking booking, CreateBookingGuestRequest request) {
        return BookingGuest.builder()
                .booking(booking)
                .fullName(request.getFullName())
                .email(request.getEmail())
                .phone(request.getPhone())
                .isPrimaryGuest(Boolean.TRUE.equals(request.getIsPrimaryGuest()))
                .build();
    }

    public BookingNightResponse toNightResponse(BookingNight night) {
        return BookingNightResponse.builder()
                .id(night.getId())
                .stayDate(night.getStayDate())
                .roomPriceId(night.getRoomPriceId())
                .roomAvailabilityId(night.getRoomAvailabilityId())
                .pricePerNight(night.getPricePerNight())
                .availabilityStatusSnapshot(night.getAvailabilityStatusSnapshot())
                .createdAt(night.getCreatedAt())
                .build();
    }

    public BookingGuestResponse toGuestResponse(BookingGuest guest) {
        return BookingGuestResponse.builder()
                .id(guest.getId())
                .fullName(guest.getFullName())
                .email(guest.getEmail())
                .phone(guest.getPhone())
                .isPrimaryGuest(guest.getIsPrimaryGuest())
                .createdAt(guest.getCreatedAt())
                .build();
    }

    /**
     * @param hotelName resolved by the caller from hotel-service; null when that
     *                  lookup failed, which the clients render as "Hotel #id"
     *                  rather than an empty heading.
     */
    public BookingResponse toResponse(Booking booking, RoomSummaryResponse room, String hotelName) {
        return BookingResponse.builder()
                .id(booking.getId())
                .bookingCode(booking.getBookingCode())
                .userId(booking.getUserId())
                .hotelId(booking.getHotelId())
                .roomId(booking.getRoomId())
                .assignedRoomUnitId(booking.getAssignedRoomUnitId())
                .roomName(room != null ? room.getRoomName() : null)
                .hotelName(hotelName)
                .checkInDate(booking.getCheckInDate())
                .checkOutDate(booking.getCheckOutDate())
                .adultCount(booking.getAdultCount())
                .childCount(booking.getChildCount())
                .nightsCount(booking.getNightsCount())
                .currency(booking.getCurrency())
                .subtotalAmount(booking.getSubtotalAmount())
                .taxAmount(booking.getTaxAmount())
                .serviceFeeAmount(booking.getServiceFeeAmount())
                .discountAmount(booking.getDiscountAmount())
                .totalAmount(booking.getTotalAmount())
                .specialRequest(booking.getSpecialRequest())
                .status(booking.getStatus())
                .paymentStatus(booking.getPaymentStatus())
                .holdExpiresAt(booking.getHoldExpiresAt())
                .confirmedAt(booking.getConfirmedAt())
                .cancelledAt(booking.getCancelledAt())
                .checkedInAt(booking.getCheckedInAt())
                .checkedOutAt(booking.getCheckedOutAt())
                .guests(booking.getGuests().stream().map(this::toGuestResponse).toList())
                .nights(booking.getNights().stream().map(this::toNightResponse).toList())
                .createdAt(booking.getCreatedAt())
                .updatedAt(booking.getUpdatedAt())
                .build();
    }
}

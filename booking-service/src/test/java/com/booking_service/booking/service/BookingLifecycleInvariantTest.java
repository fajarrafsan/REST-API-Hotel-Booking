package com.booking_service.booking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import com.booking_service.booking.dto.CheckInRequest;
import com.booking_service.booking.dto.ConfirmBookingRequest;
import com.booking_service.booking.mapper.BookingMapper;
import com.booking_service.booking.model.Booking;
import com.booking_service.booking.model.BookingStatus;
import com.booking_service.booking.model.PaymentStatus;
import com.booking_service.booking.repository.BookingRepository;
import com.booking_service.client.HotelClient;
import com.booking_service.client.PaymentInternalClient;
import com.booking_service.client.RoomClient;
import com.booking_service.client.dto.InternalPaymentResponse;
import com.booking_service.client.dto.RoomUnitSummaryResponse;
import com.booking_service.event.BookingEventPublisher;
import com.booking_service.exception.BadRequestException;
import com.booking_service.exception.ResourceNotFoundException;
import com.common.security.jwt.UserPrincipal;

class BookingLifecycleInvariantTest {

    private final BookingRepository bookingRepository = mock(BookingRepository.class);
    private final RoomClient roomClient = mock(RoomClient.class);
    private final PaymentInternalClient paymentClient = mock(PaymentInternalClient.class);
    private final HotelClient hotelClient = mock(HotelClient.class);
    private final BookingEventPublisher eventPublisher = mock(BookingEventPublisher.class);

    private final BookingServiceImpl service = new BookingServiceImpl(
            bookingRepository,
            new BookingMapper(),
            roomClient,
            paymentClient,
            hotelClient,
            eventPublisher,
            null,
            null);

    @BeforeEach
    void authenticateAdmin() {
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(new UserPrincipal(99L, "admin@roomly.test", "ADMIN", null));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void confirmCannotInventAPaidPayment() {
        Booking booking = booking(BookingStatus.WAITING_PAYMENT, PaymentStatus.PENDING);
        when(bookingRepository.findByIdForUpdate(booking.getId())).thenReturn(Optional.of(booking));
        when(paymentClient.getByBookingId(booking.getId()))
                .thenThrow(new ResourceNotFoundException("payment missing"));

        assertThatThrownBy(() -> service.confirm(booking.getId(), new ConfirmBookingRequest()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("verified payment");

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.WAITING_PAYMENT);
        assertThat(booking.getPaymentStatus()).isEqualTo(PaymentStatus.PENDING);
        verify(bookingRepository, never()).saveAndFlush(any());
    }

    @Test
    void confirmUsesMatchingPaidPayment() {
        Booking booking = booking(BookingStatus.WAITING_PAYMENT, PaymentStatus.PENDING);
        LocalDateTime paidAt = LocalDateTime.now().minusMinutes(2);
        when(bookingRepository.findByIdForUpdate(booking.getId())).thenReturn(Optional.of(booking));
        when(paymentClient.getByBookingId(booking.getId())).thenReturn(paidPayment(booking, paidAt));
        when(bookingRepository.saveAndFlush(any(Booking.class))).thenAnswer(call -> call.getArgument(0));

        service.confirm(booking.getId(), ConfirmBookingRequest.builder().paymentReference("PAY-1").build());

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(booking.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(booking.getConfirmedAt()).isEqualTo(paidAt);
        assertThat(booking.getHoldExpiresAt()).isNull();
    }

    @Test
    void checkInRejectsPendingBookingBeforeTouchingRoomUnit() {
        Booking booking = booking(BookingStatus.PENDING, PaymentStatus.PAID);
        when(bookingRepository.findByIdForUpdate(booking.getId())).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> service.checkIn(booking.getId(), CheckInRequest.builder()
                .assignedRoomUnitId(40L)
                .build()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("confirmed");

        verify(roomClient, never()).occupyRoomUnit(any(), any());
    }

    @Test
    void checkInRejectsUnitFromAnotherRoom() {
        Booking booking = booking(BookingStatus.CONFIRMED, PaymentStatus.PAID);
        when(bookingRepository.findByIdForUpdate(booking.getId())).thenReturn(Optional.of(booking));
        when(paymentClient.getByBookingId(booking.getId())).thenReturn(paidPayment(booking, LocalDateTime.now()));
        when(roomClient.getRoomUnit(40L)).thenReturn(RoomUnitSummaryResponse.builder()
                .id(40L)
                .roomId(999L)
                .hotelId(booking.getHotelId())
                .status("AVAILABLE")
                .build());

        assertThatThrownBy(() -> service.checkIn(booking.getId(), CheckInRequest.builder()
                .assignedRoomUnitId(40L)
                .build()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("does not belong");

        verify(roomClient, never()).occupyRoomUnit(any(), any());
    }

    @Test
    void checkInRequiresAvailableUnitAndVerifiedPaidPayment() {
        Booking booking = booking(BookingStatus.CONFIRMED, PaymentStatus.PAID);
        when(bookingRepository.findByIdForUpdate(booking.getId())).thenReturn(Optional.of(booking));
        when(paymentClient.getByBookingId(booking.getId())).thenReturn(paidPayment(booking, LocalDateTime.now()));
        when(roomClient.getRoomUnit(40L)).thenReturn(roomUnit(booking, "AVAILABLE"));
        when(bookingRepository.saveAndFlush(any(Booking.class))).thenAnswer(call -> call.getArgument(0));

        service.checkIn(booking.getId(), CheckInRequest.builder().assignedRoomUnitId(40L).build());

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CHECKED_IN);
        assertThat(booking.getAssignedRoomUnitId()).isEqualTo(40L);
        assertThat(booking.getCheckedInAt()).isNotNull();
        verify(roomClient).occupyRoomUnit(40L, booking.getId());
    }

    @Test
    void checkOutFailsClosedWhenRoomServiceCannotReleaseUnit() {
        Booking booking = booking(BookingStatus.CHECKED_IN, PaymentStatus.PAID);
        booking.setAssignedRoomUnitId(40L);
        when(bookingRepository.findByIdForUpdate(booking.getId())).thenReturn(Optional.of(booking));
        when(roomClient.getRoomUnit(40L)).thenReturn(roomUnit(booking, "OCCUPIED"));
        when(roomClient.checkoutRoomUnit(40L, booking.getId())).thenThrow(new RuntimeException("room unavailable"));

        assertThatThrownBy(() -> service.checkOut(booking.getId()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Check-out failed");

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CHECKED_IN);
        assertThat(booking.getCheckedOutAt()).isNull();
        verify(bookingRepository, never()).saveAndFlush(any());
    }

    @Test
    void expiredBookingContinuesWhenPaymentLookupReturnsMappedNotFound() {
        Booking booking = booking(BookingStatus.WAITING_PAYMENT, PaymentStatus.PENDING);
        booking.setHoldExpiresAt(LocalDateTime.now().minusMinutes(1));
        when(paymentClient.getByBookingId(booking.getId()))
                .thenThrow(new ResourceNotFoundException("payment missing"));
        when(bookingRepository.findByIdForUpdate(booking.getId())).thenReturn(Optional.of(booking));
        when(bookingRepository.saveAndFlush(any(Booking.class))).thenAnswer(call -> call.getArgument(0));

        service.cancelSingleExpiredBooking(booking);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(booking.getCancelledAt()).isNotNull();
        verify(roomClient).releaseAvailability(any(), any());
    }

    private Booking booking(BookingStatus status, PaymentStatus paymentStatus) {
        return Booking.builder()
                .id(1L)
                .bookingCode("BK-1")
                .userId(10L)
                .hotelId(20L)
                .roomId(30L)
                .checkInDate(LocalDate.now().minusDays(1))
                .checkOutDate(LocalDate.now().plusDays(1))
                .adultCount(1)
                .childCount(0)
                .nightsCount(2)
                .currency("IDR")
                .subtotalAmount(new BigDecimal("1000000.00"))
                .taxAmount(BigDecimal.ZERO)
                .serviceFeeAmount(BigDecimal.ZERO)
                .discountAmount(BigDecimal.ZERO)
                .totalAmount(new BigDecimal("1000000.00"))
                .status(status)
                .paymentStatus(paymentStatus)
                .holdExpiresAt(LocalDateTime.now().plusMinutes(10))
                .build();
    }

    private InternalPaymentResponse paidPayment(Booking booking, LocalDateTime paidAt) {
        return InternalPaymentResponse.builder()
                .id(2L)
                .paymentCode("PAY-1")
                .bookingId(booking.getId())
                .bookingCode(booking.getBookingCode())
                .userId(booking.getUserId())
                .hotelId(booking.getHotelId())
                .roomId(booking.getRoomId())
                .amount(booking.getTotalAmount())
                .currency(booking.getCurrency())
                .status("PAID")
                .paidAt(paidAt)
                .build();
    }

    private RoomUnitSummaryResponse roomUnit(Booking booking, String status) {
        return RoomUnitSummaryResponse.builder()
                .id(40L)
                .roomId(booking.getRoomId())
                .hotelId(booking.getHotelId())
                .roomNumber("301")
                .status(status)
                .build();
    }
}

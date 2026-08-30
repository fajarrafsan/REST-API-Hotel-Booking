package com.payment_service.payment.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import com.common.security.jwt.UserPrincipal;
import com.payment_service.client.BookingInternalClient;
import com.payment_service.client.dto.BookingSnapshotResponse;
import com.payment_service.exception.BadRequestException;
import com.payment_service.exception.ResourceNotFoundException;
import com.payment_service.payment.dto.CreatePaymentRequest;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Booking-service lookups and create-payment request hydration.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentBookingSupport {

    private static final Set<String> PAYABLE_BOOKING_STATUSES = Set.of(
            "PENDING",
            "WAITING_PAYMENT",
            "CONFIRMED");
    private static final Set<String> PAYABLE_PAYMENT_STATUSES = Set.of("UNPAID", "PENDING", "FAILED");

    private final BookingInternalClient bookingInternalClient;

    public BookingSnapshotResponse loadBookingOrThrow(Long bookingId) {
        try {
            BookingSnapshotResponse booking = bookingInternalClient.getBookingById(bookingId);
            if (booking == null || booking.getId() == null) {
                throw new ResourceNotFoundException("Booking not found with id: " + bookingId);
            }
            return booking;
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException("Booking not found with id: " + bookingId);
        } catch (FeignException ex) {
            log.error("[PaymentService] Failed to load booking {} from booking-service: {}", bookingId,
                    ex.getMessage());
            throw new BadRequestException("Unable to verify booking for payment");
        }
    }

    public void authorizePaymentCreate(UserPrincipal actor, BookingSnapshotResponse booking) {
        String role = normalize(actor.getRole());
        boolean allowed = switch (role) {
            case "ADMIN" -> true;
            case "RECEPTIONIST" -> actor.getHotelId() != null
                    && actor.getHotelId().equals(booking.getHotelId());
            case "CUSTOMER" -> actor.getUserId() != null
                    && actor.getUserId().equals(booking.getUserId());
            default -> false;
        };
        if (!allowed) {
            log.warn(
                    "[PaymentService] Denied userId={} role={} hotelId={} payment creation for bookingId={} ownerId={} hotelId={}",
                    actor.getUserId(), role, actor.getHotelId(), booking.getId(), booking.getUserId(),
                    booking.getHotelId());
            throw new AccessDeniedException("You are not authorized to pay for this booking");
        }

        String bookingStatus = normalize(booking.getStatus());
        if (!PAYABLE_BOOKING_STATUSES.contains(bookingStatus)) {
            throw new BadRequestException("Booking status " + booking.getStatus() + " cannot be paid");
        }

        if (("PENDING".equals(bookingStatus) || "WAITING_PAYMENT".equals(bookingStatus))
                && booking.getHoldExpiresAt() != null
                && !booking.getHoldExpiresAt().isAfter(LocalDateTime.now())) {
            throw new BadRequestException("Booking payment hold has expired");
        }

        String paymentStatus = normalize(booking.getPaymentStatus());
        if (!PAYABLE_PAYMENT_STATUSES.contains(paymentStatus)) {
            throw new BadRequestException(
                    "Booking payment status " + booking.getPaymentStatus() + " cannot accept a new payment");
        }
    }


    public void hydrateRequestFromBooking(CreatePaymentRequest request, BookingSnapshotResponse booking) {
        if (request.getBookingCode() != null
                && !request.getBookingCode().equalsIgnoreCase(booking.getBookingCode())) {
            throw new BadRequestException("bookingCode does not match booking");
        }
        if (request.getUserId() != null && !request.getUserId().equals(booking.getUserId())) {
            throw new BadRequestException("userId does not match booking owner");
        }
        if (request.getHotelId() != null && !request.getHotelId().equals(booking.getHotelId())) {
            throw new BadRequestException("hotelId does not match booking");
        }
        if (request.getRoomId() != null && !request.getRoomId().equals(booking.getRoomId())) {
            throw new BadRequestException("roomId does not match booking");
        }
        if (request.getAmount() != null
                && booking.getTotalAmount() != null
                && request.getAmount().compareTo(booking.getTotalAmount()) != 0) {
            throw new BadRequestException("amount does not match booking total");
        }
        if (request.getCurrency() != null
                && booking.getCurrency() != null
                && !request.getCurrency().equalsIgnoreCase(booking.getCurrency())) {
            throw new BadRequestException("currency does not match booking");
        }

        if (booking.getTotalAmount() == null || booking.getTotalAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Booking total amount is invalid");
        }

        request.setBookingId(booking.getId());
        request.setBookingCode(booking.getBookingCode());
        request.setUserId(booking.getUserId());
        request.setHotelId(booking.getHotelId());
        request.setRoomId(booking.getRoomId());
        request.setAmount(booking.getTotalAmount());
        if (booking.getCurrency() != null && !booking.getCurrency().isBlank()) {
            request.setCurrency(booking.getCurrency());
        }
    }

    public boolean isBookingAlreadyCancelled(Long bookingId) {
        if (bookingId == null) {
            return false;
        }
        try {
            BookingSnapshotResponse booking = bookingInternalClient.getBookingById(bookingId);
            if (booking == null || booking.getStatus() == null) {
                return false;
            }
            return "CANCELLED".equals(booking.getStatus().trim().toUpperCase());
        } catch (Exception ex) {
            log.warn("[PaymentService] Could not check booking {} status for expire suppression: {}",
                    bookingId, ex.getMessage());
            return false;
        }
    }

    /**
     * Staff public refunds require a terminal booking ({@code CANCELLED}/{@code EXPIRED}/{@code NO_SHOW}).
     * ADMIN may override with {@code force=true} and a non-blank reason.
     */
    public void assertStaffRefundAllowed(
            BookingSnapshotResponse booking,
            Boolean force,
            String reason,
            String role
    ) {
        String bookingStatus = normalize(booking.getStatus());
        if ("CANCELLED".equals(bookingStatus)
                || "EXPIRED".equals(bookingStatus)
                || "NO_SHOW".equals(bookingStatus)) {
            return;
        }

        boolean forceRefund = Boolean.TRUE.equals(force);
        if (!forceRefund) {
            throw new BadRequestException(
                    "Booking must be CANCELLED, EXPIRED, or NO_SHOW before refund. "
                            + "Use force=true with reason (ADMIN only) to override.");
        }

        if (!"ADMIN".equalsIgnoreCase(role)) {
            throw new AccessDeniedException("Only ADMIN can force-refund an active booking");
        }
        if (reason == null || reason.isBlank()) {
            throw new BadRequestException("reason is required when force=true");
        }

        log.warn(
                "[PaymentService] ADMIN force-refund on active booking {} (status={}): {}",
                booking.getId(), booking.getStatus(), reason.trim());
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }
}

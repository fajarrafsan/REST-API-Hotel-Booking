package com.booking_service.booking.cancellation.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.booking_service.booking.cancellation.dto.request.CreateBookingCancellationRequest;
import com.booking_service.booking.cancellation.dto.request.CreateBookingRefundRequest;
import com.booking_service.booking.cancellation.dto.request.MarkBookingRefundFailedRequest;
import com.booking_service.booking.cancellation.dto.request.MarkBookingRefundSuccessRequest;
import com.booking_service.booking.cancellation.dto.response.BookingCancellationResponse;
import com.booking_service.booking.cancellation.dto.response.BookingRefundResponse;
import com.booking_service.booking.cancellation.mapper.BookingCancellationMapper;
import com.booking_service.booking.cancellation.mapper.BookingRefundMapper;
import com.booking_service.booking.cancellation.model.BookingCancellation;
import com.booking_service.booking.cancellation.model.BookingRefund;
import com.booking_service.booking.cancellation.model.CancellationStatus;
import com.booking_service.booking.cancellation.model.CancellationType;
import com.booking_service.booking.cancellation.model.CancelledByRole;
import com.booking_service.booking.cancellation.model.RefundGateway;
import com.booking_service.booking.cancellation.model.RefundStatus;
import com.booking_service.booking.cancellation.policy.CancellationPolicyEvaluation;
import com.booking_service.booking.cancellation.policy.CancellationPolicyEvaluator;
import com.booking_service.booking.cancellation.policy.CancellationPolicySnapshot;
import com.booking_service.booking.cancellation.repository.BookingCancellationRepository;
import com.booking_service.booking.cancellation.repository.BookingRefundRepository;
import com.booking_service.booking.model.Booking;
import com.booking_service.booking.model.BookingStatus;
import com.booking_service.booking.model.PaymentStatus;
import com.booking_service.booking.repository.BookingRepository;
import com.booking_service.client.PaymentInternalClient;
import com.booking_service.client.RoomClient;
import com.booking_service.client.dto.InternalPaymentResponse;
import com.booking_service.client.dto.RefundPaymentRequest;
import com.booking_service.client.dto.ReleaseAvailabilityRequest;
import com.booking_service.event.BookingEventPublisher;
import com.booking_service.exception.BadRequestException;
import com.booking_service.exception.ResourceNotFoundException;
import com.common.messaging.EventType;
import com.common.security.jwt.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingCancellationServiceImpl implements BookingCancellationService {

    private final BookingRepository bookingRepository;
    private final BookingCancellationRepository cancellationRepository;
    private final BookingRefundRepository refundRepository;
    private final BookingCancellationMapper cancellationMapper;
    private final BookingRefundMapper refundMapper;
    private final CancellationPolicyEvaluator policyEvaluator;
    private final PaymentInternalClient paymentInternalClient;
    private final RoomClient roomClient;
    private final BookingEventPublisher bookingEventPublisher;
    private final ObjectMapper objectMapper;
    private final EntityManager entityManager;

    private BookingCancellationServiceImpl self;

    @Lazy
    @Autowired
    public void setSelf(BookingCancellationServiceImpl self) {
        this.self = self;
    }

    @Override
    @Transactional
    public BookingCancellationResponse cancelBooking(Long bookingId, CreateBookingCancellationRequest request) {
        log.info("[BookingCancellationService] Processing cancel booking request for booking ID: {}", bookingId);
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));

        Actor actor = resolveActor();
        validateOwnership(booking, actor);
        validateCancellable(booking);

        if (cancellationRepository.existsByBooking_Id(bookingId)) {
            throw new BadRequestException("Cancellation already exists for this booking");
        }

        CancellationPolicySnapshot snapshot = readSnapshot(booking);
        CancellationPolicyEvaluation evaluation = policyEvaluator.evaluate(booking, snapshot);

        InternalPaymentResponse payment = findPaymentQuietly(bookingId);

        BookingCancellation cancellation = BookingCancellation.builder()
                .booking(booking)
                .paymentId(payment != null ? payment.getId() : null)
                .cancelledByUserId(actor.userId())
                .cancelledByRole(actor.role())
                .cancellationType(resolveCancellationType(actor.role()))
                .cancellationReason(request != null ? request.getReason() : null)
                .cancellationPolicySnapshot(booking.getCancellationPolicySnapshot())
                .refundable(evaluation.isRefundable())
                .cancellationFeeAmount(evaluation.getCancellationFeeAmount())
                .refundAmount(evaluation.getRefundAmount())
                .refundStatus(evaluation.getRefundStatus())
                .status(CancellationStatus.REQUESTED)
                .build();

        try {
            cancellation = cancellationRepository.saveAndFlush(cancellation);
        } catch (DataIntegrityViolationException ex) {
            throw new BadRequestException("Cancellation already exists for this booking");
        }

        if (booking.getPaymentStatus() != PaymentStatus.PAID) {
            return completeUnpaidCancel(booking, cancellation, payment);
        }

        if (evaluation.getRefundAmount() != null && evaluation.getRefundAmount().compareTo(BigDecimal.ZERO) > 0) {
            log.info("[BookingCancellationService] Executing completePaidRefundableCancel for booking ID: {}", bookingId);
            return completePaidRefundableCancel(booking, cancellation, payment, evaluation, request);
        }

        log.info("[BookingCancellationService] Executing completePaidNonRefundableCancel for booking ID: {}", bookingId);
        return completePaidNonRefundableCancel(booking, cancellation);
    }

    /**
     * Booking owns cancel/release/event. Commit CANCELLED + BOOKING_CANCELLED in a
     * nested transaction first so payment-sync / Midtrans expire cannot race and
     * emit BOOKING_EXPIRED / PAYMENT_EXPIRED for a user-initiated cancel.
     */
    private BookingCancellationResponse completeUnpaidCancel(
            Booking booking,
            BookingCancellation cancellation,
            InternalPaymentResponse payment
    ) {
        self.commitBookingCancelled(booking.getId());

        if (payment != null && isCancellablePaymentStatus(payment.getStatus())) {
            try {
                paymentInternalClient.cancel(payment.getId());
            } catch (Exception ex) {
                log.warn("[Cancellation] Payment cancel skipped for booking {}: {}",
                        booking.getId(), ex.getMessage());
            }
        }

        return finalizeCancellationRecord(cancellation, RefundStatus.NOT_REQUIRED, false, BigDecimal.ZERO);
    }

    /**
     * Payment refund is system of record for status/release via payment-sync.
     * Booking only finalizes cancellation/refund rows (no local REFUNDED write).
     */
    private BookingCancellationResponse completePaidRefundableCancel(
            Booking booking,
            BookingCancellation cancellation,
            InternalPaymentResponse payment,
            CancellationPolicyEvaluation evaluation,
            CreateBookingCancellationRequest request
    ) {
        if (payment == null || !"PAID".equalsIgnoreCase(payment.getStatus())) {
            throw new BadRequestException("Paid booking has no PAID payment to refund");
        }

        BookingRefund refund = BookingRefund.builder()
                .cancellation(cancellation)
                .paymentId(payment.getId())
                .refundCode(generateRefundCode())
                .gateway(RefundGateway.MIDTRANS)
                .refundAmount(evaluation.getRefundAmount())
                .refundReason(request != null ? request.getReason() : null)
                .status(RefundStatus.PENDING)
                .requestedAt(LocalDateTime.now())
                .build();
        refund = refundRepository.saveAndFlush(refund);
        cancellation.setRefund(refund);
        cancellation.setRefundStatus(RefundStatus.PENDING);
        cancellation.setPaymentId(payment.getId());

        bookingEventPublisher.publishRefundEvent(
                EventType.REFUND_REQUESTED,
                booking,
                refund.getId(),
                evaluation.getRefundAmount(),
                null);

        try {
            paymentInternalClient.refund(payment.getId(), RefundPaymentRequest.builder()
                    .amount(evaluation.getRefundAmount())
                    .reason(request != null ? request.getReason() : "Booking cancelled")
                    .build());

            markRefundSuccessInternal(refund, MarkBookingRefundSuccessRequest.builder()
                    .gatewayOrderId(payment.getPaymentCode())
                    .build());

            Booking refreshed = refreshBooking(booking.getId());
            if (refreshed.getStatus() != BookingStatus.CANCELLED) {
                // Sync failed — cancel booking locally but never write payment REFUNDED.
                self.commitBookingCancelled(refreshed.getId());
            }

            return finalizeCancellationRecord(cancellation, RefundStatus.REFUNDED, true, evaluation.getRefundAmount());
        } catch (Exception ex) {
            Booking refreshed = refreshBooking(booking.getId());
            if (refreshed.getStatus() == BookingStatus.CANCELLED
                    && refreshed.getPaymentStatus() == PaymentStatus.REFUNDED) {
                // Gateway + sync likely succeeded; Feign/client failed afterward.
                log.warn("[Cancellation] Treating refund as success after sync for booking {}: {}",
                        booking.getId(), ex.getMessage());
                markRefundSuccessInternal(refund, MarkBookingRefundSuccessRequest.builder()
                        .gatewayOrderId(payment.getPaymentCode())
                        .rawResponse(ex.getMessage())
                        .build());
                return finalizeCancellationRecord(cancellation, RefundStatus.REFUNDED, true,
                        evaluation.getRefundAmount());
            }

            log.error("[Cancellation] Refund failed for booking {}: {}", booking.getId(), ex.getMessage());
            markRefundFailedInternal(refund, MarkBookingRefundFailedRequest.builder()
                    .failureReason(ex.getMessage())
                    .build());
            cancellation.setRefundStatus(RefundStatus.FAILED);
            cancellationRepository.save(cancellation);

            bookingEventPublisher.publishRefundEvent(
                    EventType.REFUND_FAILED,
                    booking,
                    refund.getId(),
                    evaluation.getRefundAmount(),
                    ex.getMessage());

            throw new BadRequestException("Refund failed: " + ex.getMessage());
        }
    }

    private BookingCancellationResponse completePaidNonRefundableCancel(
            Booking booking,
            BookingCancellation cancellation
    ) {
        self.commitBookingCancelled(booking.getId());
        return finalizeCancellationRecord(cancellation, RefundStatus.NOT_REQUIRED, false, BigDecimal.ZERO);
    }

    /**
     * Commits booking CANCELLED immediately so peer payment expire/sync sees a
     * terminal booking and skips expire notifications.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void commitBookingCancelled(Long bookingId) {
        ensureBookingCancelled(bookingId);
    }

    private void ensureBookingCancelled(Booking booking) {
        ensureBookingCancelled(booking.getId());
    }

    private void ensureBookingCancelled(Long bookingId) {
        Booking current = refreshBooking(bookingId);
        if (current.getStatus() == BookingStatus.CANCELLED) {
            return;
        }

        releaseAvailabilityOrFail(current);
        current.setStatus(BookingStatus.CANCELLED);
        current.setCancelledAt(LocalDateTime.now());
        // Do not mutate paymentStatus here — payment-service remains system of record.
        Booking saved = bookingRepository.saveAndFlush(current);
        // Ensure guest details are available for the cancellation email payload.
        if (saved.getGuests() != null) {
            saved.getGuests().size();
        }
        bookingEventPublisher.publish(EventType.BOOKING_CANCELLED, saved);
    }

    private BookingCancellationResponse finalizeCancellationRecord(
            BookingCancellation cancellation,
            RefundStatus refundStatus,
            boolean refundable,
            BigDecimal refundAmount
    ) {
        cancellation.setStatus(CancellationStatus.COMPLETED);
        cancellation.setCancelledAt(LocalDateTime.now());
        cancellation.setRefundStatus(refundStatus);
        cancellation.setRefundable(refundable);
        cancellation.setRefundAmount(refundAmount);
        if (refundStatus == RefundStatus.NOT_REQUIRED) {
            cancellation.setRefundable(false);
            cancellation.setRefundAmount(BigDecimal.ZERO);
        }
        cancellation = cancellationRepository.save(cancellation);
        return cancellationMapper.toResponse(cancellation);
    }

    @Override
    @Transactional(readOnly = true)
    public BookingCancellationResponse getByBookingId(Long bookingId) {
        log.info("[BookingCancellationService] Fetching cancellation by booking ID: {}", bookingId);
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));
        validateOwnership(booking, resolveActor());

        BookingCancellation cancellation = cancellationRepository.findByBooking_Id(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Cancellation not found for booking id: " + bookingId));
        log.info("[BookingCancellationService] Successfully fetched cancellation for booking ID: {}", bookingId);
        return cancellationMapper.toResponse(cancellation);
    }

    @Override
    @Transactional(readOnly = true)
    public BookingCancellationResponse getById(Long cancellationId) {
        BookingCancellation cancellation = cancellationRepository.findById(cancellationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Cancellation not found with id: " + cancellationId));
        Booking booking = bookingRepository.findById(cancellation.getBooking().getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Booking not found for cancellation id: " + cancellationId));
        validateOwnership(booking, resolveActor());
        return cancellationMapper.toResponse(cancellation);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingCancellationResponse> getAll() {
        log.info("[BookingCancellationService] Fetching all cancellations");
        List<BookingCancellationResponse> responses = cancellationRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(cancellationMapper::toResponse)
                .toList();
        log.info("[BookingCancellationService] Successfully fetched {} cancellations", responses.size());
        return responses;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingCancellationResponse> getByStatus(String status) {
        log.info("[BookingCancellationService] Fetching cancellations by status: {}", status);
        CancellationStatus parsed = parseCancellationStatus(status);
        List<BookingCancellationResponse> responses = cancellationRepository.findByStatusOrderByCreatedAtDesc(parsed).stream()
                .map(cancellationMapper::toResponse)
                .toList();
        log.info("[BookingCancellationService] Successfully fetched {} cancellations for status: {}", responses.size(), status);
        return responses;
    }

    @Override
    @Transactional
    public BookingRefundResponse createRefund(Long cancellationId, CreateBookingRefundRequest request) {
        BookingCancellation cancellation = cancellationRepository.findById(cancellationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Cancellation not found with id: " + cancellationId));

        if (refundRepository.existsByCancellation_Id(cancellationId)) {
            throw new BadRequestException("Refund already exists for this cancellation");
        }

        BookingRefund refund = BookingRefund.builder()
                .cancellation(cancellation)
                .paymentId(request.getPaymentId())
                .refundCode(generateRefundCode())
                .gateway(request.getGateway())
                .refundAmount(request.getRefundAmount())
                .refundReason(request.getRefundReason())
                .gatewayOrderId(request.getGatewayOrderId())
                .status(RefundStatus.PENDING)
                .requestedAt(LocalDateTime.now())
                .build();

        refund = refundRepository.save(refund);
        cancellation.setRefundStatus(RefundStatus.PENDING);
        cancellation.setRefundAmount(request.getRefundAmount());
        cancellation.setPaymentId(request.getPaymentId());
        cancellationRepository.save(cancellation);

        return refundMapper.toResponse(refund);
    }

    @Override
    @Transactional(readOnly = true)
    public BookingRefundResponse getRefundByCode(String refundCode) {
        BookingRefund refund = refundRepository.findByRefundCode(refundCode)
                .orElseThrow(() -> new ResourceNotFoundException("Refund not found with code: " + refundCode));
        return refundMapper.toResponse(refund);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingRefundResponse> getAllRefunds() {
        return refundRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(refundMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingRefundResponse> getRefundsByStatus(String status) {
        RefundStatus parsed = parseRefundStatus(status);
        return refundRepository.findByStatusOrderByCreatedAtDesc(parsed).stream()
                .map(refundMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public BookingRefundResponse markRefundSuccess(Long refundId, MarkBookingRefundSuccessRequest request) {
        BookingRefund refund = refundRepository.findById(refundId)
                .orElseThrow(() -> new ResourceNotFoundException("Refund not found with id: " + refundId));
        markRefundSuccessInternal(refund, request);
        return refundMapper.toResponse(refund);
    }

    @Override
    @Transactional
    public BookingRefundResponse markRefundFailed(Long refundId, MarkBookingRefundFailedRequest request) {
        BookingRefund refund = refundRepository.findById(refundId)
                .orElseThrow(() -> new ResourceNotFoundException("Refund not found with id: " + refundId));
        markRefundFailedInternal(refund, request);
        return refundMapper.toResponse(refund);
    }

    private void markRefundSuccessInternal(BookingRefund refund, MarkBookingRefundSuccessRequest request) {
        refund.setStatus(RefundStatus.REFUNDED);
        refund.setProcessedAt(LocalDateTime.now());
        if (request != null) {
            refund.setGatewayRefundId(request.getGatewayRefundId());
            if (request.getGatewayOrderId() != null) {
                refund.setGatewayOrderId(request.getGatewayOrderId());
            }
            refund.setRawResponse(request.getRawResponse());
        }
        refundRepository.save(refund);
    }

    private void markRefundFailedInternal(BookingRefund refund, MarkBookingRefundFailedRequest request) {
        refund.setStatus(RefundStatus.FAILED);
        refund.setFailedAt(LocalDateTime.now());
        if (request != null) {
            refund.setFailureReason(request.getFailureReason());
            refund.setRawResponse(request.getRawResponse());
        }
        refundRepository.save(refund);
    }

    private void validateCancellable(Booking booking) {
        BookingStatus status = booking.getStatus();
        if (status == BookingStatus.CANCELLED) {
            throw new BadRequestException("Booking already cancelled");
        }
        if (status == BookingStatus.EXPIRED) {
            throw new BadRequestException("Expired booking cannot be cancelled");
        }
        if (status == BookingStatus.CHECKED_IN || status == BookingStatus.CHECKED_OUT) {
            throw new BadRequestException("Checked-in or checked-out booking cannot be cancelled");
        }
        if (status != BookingStatus.PENDING
                && status != BookingStatus.WAITING_PAYMENT
                && status != BookingStatus.CONFIRMED) {
            throw new BadRequestException("Booking cannot be cancelled in status: " + status);
        }
    }

    private void validateOwnership(Booking booking, Actor actor) {
        if (actor.role() == CancelledByRole.ADMIN) {
            return;
        }
        if (actor.role() == CancelledByRole.RECEPTIONIST
                && actor.hotelId() != null
                && actor.hotelId().equals(booking.getHotelId())) {
            return;
        }
        if (actor.role() == CancelledByRole.CUSTOMER
                && booking.getUserId() != null
                && booking.getUserId().equals(actor.userId())) {
            return;
        }
        log.warn(
                "[BookingCancellationService] Denied userId={} role={} hotelId={} access to bookingId={} ownedBy={} hotelId={}",
                actor.userId(), actor.role(), actor.hotelId(), booking.getId(), booking.getUserId(),
                booking.getHotelId());
        throw new AccessDeniedException("You are not authorized to access this booking");
    }

    private Actor resolveActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("User is not authenticated");
        }
        Object principalObj = authentication.getPrincipal();
        if (!(principalObj instanceof UserPrincipal principal)) {
            throw new AccessDeniedException("Invalid authentication details");
        }

        CancelledByRole role = mapRole(principal.getRole());
        return new Actor(principal.getUserId(), role, principal.getHotelId());
    }

    private CancelledByRole mapRole(String role) {
        if (role == null) {
            throw new AccessDeniedException("Unsupported booking cancellation role");
        }
        try {
            return CancelledByRole.valueOf(role.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new AccessDeniedException("Unsupported booking cancellation role");
        }
    }

    private CancellationType resolveCancellationType(CancelledByRole role) {
        return switch (role) {
            case ADMIN, RECEPTIONIST -> CancellationType.HOTEL_CANCELLED;
            case SYSTEM -> CancellationType.SYSTEM_EXPIRED;
            default -> CancellationType.CUSTOMER_CANCELLED;
        };
    }

    private CancellationPolicySnapshot readSnapshot(Booking booking) {
        String json = booking.getCancellationPolicySnapshot();
        if (json == null || json.isBlank()) {
            return CancellationPolicySnapshot.builder()
                    .refundable(Boolean.TRUE.equals(booking.getPolicyRefundable()))
                    .freeCancelDays(booking.getPolicyFreeCancelDays() == null ? 0 : booking.getPolicyFreeCancelDays())
                    .feeType("FULL")
                    .build();
        }
        try {
            return objectMapper.readValue(json, CancellationPolicySnapshot.class);
        } catch (Exception ex) {
            log.warn("[Cancellation] Failed to parse policy snapshot for booking {}: {}",
                    booking.getId(), ex.getMessage());
            return CancellationPolicySnapshot.builder()
                    .refundable(Boolean.TRUE.equals(booking.getPolicyRefundable()))
                    .freeCancelDays(booking.getPolicyFreeCancelDays() == null ? 0 : booking.getPolicyFreeCancelDays())
                    .feeType("FULL")
                    .build();
        }
    }

    private InternalPaymentResponse findPaymentQuietly(Long bookingId) {
        try {
            return paymentInternalClient.getByBookingId(bookingId);
        } catch (ResourceNotFoundException ex) {
            return null;
        } catch (Exception ex) {
            log.warn("[Cancellation] Payment lookup failed for booking {}: {}", bookingId, ex.getMessage());
            return null;
        }
    }

    private boolean isCancellablePaymentStatus(String status) {
        if (status == null) {
            return false;
        }
        String normalized = status.trim().toUpperCase();
        return "PENDING".equals(normalized) || "FAILED".equals(normalized);
    }

    private void releaseAvailabilityOrFail(Booking booking) {
        try {
            roomClient.releaseAvailability(booking.getRoomId(), ReleaseAvailabilityRequest.builder()
                    .checkInDate(booking.getCheckInDate())
                    .checkOutDate(booking.getCheckOutDate())
                    .quantity(1)
                    .bookingCode(booking.getBookingCode())
                    .build());
        } catch (Exception ex) {
            log.error("[Cancellation] Failed to release availability for booking {}", booking.getId(), ex);
            throw new BadRequestException(
                    "The system is currently busy and failed to cancel the booking. Please try again later.");
        }
    }

    private Booking refreshBooking(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));
        entityManager.refresh(booking);
        return booking;
    }

    private String generateRefundCode() {
        return "RF-" + LocalDateTime.now().toLocalDate().toString().replace("-", "") + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private CancellationStatus parseCancellationStatus(String status) {
        try {
            return CancellationStatus.valueOf(status.trim().toUpperCase());
        } catch (Exception ex) {
            throw new BadRequestException("Invalid cancellation status: " + status);
        }
    }

    private RefundStatus parseRefundStatus(String status) {
        try {
            return RefundStatus.valueOf(status.trim().toUpperCase());
        } catch (Exception ex) {
            throw new BadRequestException("Invalid refund status: " + status);
        }
    }

    private record Actor(Long userId, CancelledByRole role, Long hotelId) {
    }
}

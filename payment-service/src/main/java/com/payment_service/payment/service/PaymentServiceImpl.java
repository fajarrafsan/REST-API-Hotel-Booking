package com.payment_service.payment.service;

import com.common.messaging.EventType;
import com.common.security.jwt.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.payment_service.client.BookingInternalClient;
import com.payment_service.client.dto.BookingSnapshotResponse;
import com.payment_service.exception.BadRequestException;
import com.payment_service.exception.ResourceNotFoundException;
import com.payment_service.exception.WebhookProcessingException;
import com.payment_service.payment.dto.*;
import com.payment_service.payment.gateway.PaymentGatewayClient;
import com.payment_service.payment.gateway.PaymentGatewayTransactionResult;
import com.payment_service.payment.integration.BookingPaymentSyncService;
import com.payment_service.payment.mapper.PaymentMapper;
import com.payment_service.payment.models.Payment;
import com.payment_service.payment.models.PaymentEvent;
import com.payment_service.payment.models.PaymentStatus;
import com.payment_service.payment.repository.PaymentEventRepository;
import com.payment_service.payment.repository.PaymentRepository;
import com.payment_service.security.MidtransSignatureVerifier;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentEventRepository paymentEventRepository;
    private final PaymentMapper paymentMapper;
    private final PaymentGatewayClient gatewayClient;
    private final ObjectMapper objectMapper;
    private final MidtransSignatureVerifier signatureVerifier;
    private final BookingPaymentSyncService bookingPaymentSyncService;
    private final BookingInternalClient bookingInternalClient;
    private final com.payment_service.event.PaymentEventPublisher paymentEventPublisher;

    private static final Set<String> PAYABLE_BOOKING_STATUSES = Set.of("PENDING", "CONFIRMED");
    private static final Set<String> PAYABLE_PAYMENT_STATUSES = Set.of("UNPAID", "PENDING", "FAILED");

    private PaymentServiceImpl self;

    @org.springframework.context.annotation.Lazy
    @org.springframework.beans.factory.annotation.Autowired
    public void setSelf(PaymentServiceImpl self) {
        this.self = self;
    }

    @Override
    public CreatePaymentResponse create(CreatePaymentRequest request) {
        UserPrincipal actor = requireAuthenticatedPrincipal();
        BookingSnapshotResponse booking = loadBookingOrThrow(request.getBookingId());
        authorizePaymentCreate(actor, booking);
        hydrateRequestFromBooking(request, booking);

        log.info("[PaymentService] Initiating payment creation for bookingId: {} by userId={} role={} (Total: {})",
                request.getBookingId(), actor.getUserId(), actor.getRole(), request.getAmount());

        Payment payment = self.registerInitialPayment(request, actor);
        if (payment.getStatus() != PaymentStatus.PENDING) {
            return paymentMapper.toCreateResponse(payment);
        }

        // Reused PENDING payment that already has a Snap session — return as-is.
        if (payment.getSnapToken() != null && !payment.getSnapToken().isBlank()) {
            return paymentMapper.toCreateResponse(payment);
        }

        String orderId = payment.getOrderId();

        try {
            log.debug("[PaymentService] Calling Midtrans gateway client to register order session: {}", orderId);
            PaymentGatewayTransactionResult gatewayResult = gatewayClient.createTransaction(payment, request);

            payment = self.completePaymentSuccessful(payment.getId(), gatewayResult);

            try {
                bookingPaymentSyncService.sync(payment, PaymentStatus.PENDING);
            } catch (Exception e) {
                log.warn("[PaymentService] Booking sync skipped after payment create (booking: {}): {}",
                        request.getBookingId(), e.getMessage());
            }

            return paymentMapper.toCreateResponse(payment);
        } catch (Exception ex) {
            log.error("[PaymentService] FATAL: Midtrans gateway creation failed for order ID: {}!", orderId, ex);
            self.completePaymentFailed(payment.getId(), ex.getMessage());
            throw new BadRequestException(
                    "Failed to create Midtrans payment session: " + ex.getMessage());
        }
    }

    @Transactional
    public Payment registerInitialPayment(CreatePaymentRequest request, UserPrincipal actor) {
        Optional<Payment> existingOpt = paymentRepository.findByBookingId(request.getBookingId());
        if (existingOpt.isPresent()) {
            Payment existing = existingOpt.get();
            validatePaymentOwnership(existing, actor);
            if (existing.getStatus() == PaymentStatus.PENDING) {
                log.info("[PaymentService] Found existing PENDING payment for bookingId: {}. Reusing snapToken: {}",
                        request.getBookingId(), existing.getSnapToken());
                return existing;
            }
            if (existing.getStatus() == PaymentStatus.FAILED
                    || existing.getStatus() == PaymentStatus.EXPIRED
                    || existing.getStatus() == PaymentStatus.CANCELLED) {
                log.info("[PaymentService] Replacing {} payment id={} for bookingId={}",
                        existing.getStatus(), existing.getId(), request.getBookingId());
                paymentRepository.delete(existing);
                paymentRepository.flush();
            } else {
                log.warn("[PaymentService] Rejecting create request. Payment already processed for bookingId: {}",
                        request.getBookingId());
                throw new BadRequestException("Payment already exists for this booking");
            }
        }

        String paymentCode = generatePaymentCode();
        String orderId = paymentCode;

        Payment payment = paymentMapper.toEntity(request, paymentCode, orderId);
        return paymentRepository.save(payment);
    }

    @Transactional
    public Payment completePaymentSuccessful(Long paymentId, PaymentGatewayTransactionResult gatewayResult) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for completion: " + paymentId));

        payment.setTransactionId(gatewayResult.getTransactionId());
        payment.setSnapToken(gatewayResult.getToken());
        payment.setRedirectUrl(gatewayResult.getRedirectUrl());
        payment.setRawResponse(gatewayResult.getRawResponse());
        payment = paymentRepository.save(payment);

        addEvent(payment, null, PaymentStatus.PENDING, "PAYMENT_CREATED",
                "Payment transaction created successfully", gatewayResult.getRawResponse());

        paymentEventPublisher.publish(EventType.PAYMENT_CREATED, payment);

        log.info("[PaymentService] Successfully generated Snap Token ({}) for Order ID: {}",
                gatewayResult.getToken(), payment.getOrderId());

        return payment;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void completePaymentFailed(Long paymentId, String failureReason) {
        paymentRepository.findById(paymentId).ifPresent(payment -> {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason(failureReason);
            paymentRepository.save(payment);

            addEvent(payment, PaymentStatus.PENDING, PaymentStatus.FAILED, "PAYMENT_CREATE_FAILED",
                    failureReason, null);
            paymentEventPublisher.publish(EventType.PAYMENT_FAILED, payment);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getById(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id: " + paymentId));

        validatePaymentOwnership(payment);
        return paymentMapper.toResponse(payment);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getByBookingId(Long bookingId) {
        Payment payment = paymentRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for booking id: " + bookingId));

        validatePaymentOwnership(payment);

        return paymentMapper.toResponse(payment);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentResponse> getAll() {
        return paymentRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(paymentMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentResponse> getByStatus(String status) {
        PaymentStatus paymentStatus;
        try {
            paymentStatus = PaymentStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid payment status: " + status);
        }
        return paymentRepository.findByStatusOrderByCreatedAtDesc(paymentStatus)
                .stream()
                .map(paymentMapper::toResponse)
                .toList();
    }

    @Override
    public PaymentResponse handleWebhook(PaymentWebhookRequest request) {
        if (request == null) {
            throw new WebhookProcessingException("Webhook payload is required");
        }
        log.info("[PaymentService] Starting webhook handler for Order ID: {}", request.getOrderId());

        if (request.getOrderId() == null || request.getOrderId().isBlank()) {
            throw new WebhookProcessingException("order_id is required");
        }

        if (request.getStatusCode() == null || request.getGrossAmount() == null || request.getSignatureKey() == null) {
            throw new WebhookProcessingException("Missing required webhook fields");
        }

        Payment payment = paymentRepository.findByOrderId(request.getOrderId()).orElse(null);
        if (payment == null) {
            log.warn("[PaymentService] Webhook rejected. Order ID not found: {}", request.getOrderId());
            throw new WebhookProcessingException("Payment not found for order id: " + request.getOrderId());
        }

        log.debug("[PaymentService] Verifying webhook signature via SHA-512 comparison");
        signatureVerifier.verify(
                request.getOrderId(),
                request.getStatusCode(),
                request.getGrossAmount(),
                request.getSignatureKey());

        PaymentStatus incomingStatus = resolvePaymentStatus(request.getTransactionStatus());
        PaymentStatus currentStatus = payment.getStatus();
        log.info("[PaymentService] Parsed incoming status for Order ID: {} -> {}, Current status in DB: {}",
                request.getOrderId(), incomingStatus, currentStatus);

        // Same-status retries and already-terminal payments must not re-sync or
        // re-publish.
        if (currentStatus == incomingStatus || isTerminalStatus(currentStatus)) {
            log.info("[PaymentService] Ignoring webhook for Order ID {} (current={}, incoming={})",
                    request.getOrderId(), currentStatus, incomingStatus);
            return paymentMapper.toResponse(payment);
        }

        Payment updated = self.applyWebhook(payment.getId(), request, incomingStatus);

        try {
            bookingPaymentSyncService.sync(updated, incomingStatus);
        } catch (Exception e) {
            log.warn("[PaymentService] Booking sync skipped after webhook (booking: {}): {}",
                    updated.getBookingId(), e.getMessage());
        }

        return paymentMapper.toResponse(updated);
    }

    @Transactional
    public Payment applyWebhook(Long paymentId, PaymentWebhookRequest request, PaymentStatus incomingStatus) {
        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for webhook: " + paymentId));

        if (payment.getStatus() == incomingStatus || isTerminalStatus(payment.getStatus())) {
            log.warn("[PaymentService] Ignoring webhook. Payment ID {} already in state: {}",
                    payment.getId(), payment.getStatus());
            return payment;
        }

        PaymentStatus oldStatus = payment.getStatus();

        payment.setPaymentMethod(
                request.getPaymentType() != null ? request.getPaymentType() : payment.getPaymentMethod());
        payment.setTransactionId(
                request.getTransactionId() != null ? request.getTransactionId() : payment.getTransactionId());
        payment.setRawRequest(toJson(request));
        // Keep snap create rawResponse; webhook body is stored on rawRequest + payment_events.
        payment.setStatus(incomingStatus);

        if (request.getFailureReason() != null) {
            payment.setFailureReason(request.getFailureReason());
        }

        applyStatusTimestamps(payment, incomingStatus, request);

        payment = paymentRepository.save(payment);

        addEvent(
                payment,
                oldStatus,
                incomingStatus,
                "WEBHOOK_RECEIVED",
                "Webhook processed: " + request.getTransactionStatus(),
                toJson(request));

        log.info("[PaymentService] Webhook successfully applied database changes. Order ID: {} -> Status: {}",
                request.getOrderId(), incomingStatus);

        Payment updated = payment;
        resolveWebhookEventType(incomingStatus, updated.getBookingId())
                .ifPresent(eventType -> paymentEventPublisher.publish(eventType, updated));

        return payment;
    }

    /**
     * PENDING is intentionally silent here: the customer already got a
     * PAYMENT_CREATED notification when the transaction was opened.
     * EXPIRED is also silent when the booking was already user-cancelled.
     */
    private Optional<EventType> resolveWebhookEventType(PaymentStatus status, Long bookingId) {
        if (status == PaymentStatus.EXPIRED && isBookingAlreadyCancelled(bookingId)) {
            log.info("[PaymentService] Suppressing PAYMENT_EXPIRED for booking {} (already cancelled)", bookingId);
            return Optional.empty();
        }
        return switch (status) {
            case PAID -> Optional.of(EventType.PAYMENT_SUCCESS);
            case FAILED -> Optional.of(EventType.PAYMENT_FAILED);
            case EXPIRED -> Optional.of(EventType.PAYMENT_EXPIRED);
            case REFUNDED -> Optional.of(EventType.REFUND_SUCCESS);
            default -> Optional.empty();
        };
    }

    @Override
    public PaymentResponse cancel(Long paymentId) {
        log.info("[PaymentService] Manual cancel requested for paymentId: {}", paymentId);
        Payment payment = getPaymentOrThrow(paymentId);
        if (!isInternalRequest()) {
            validatePaymentOwnership(payment);
        }

        if (isTerminalStatus(payment.getStatus())) {
            String message = payment.getStatus() == PaymentStatus.PAID
                    ? "PAID payment cannot be cancelled. Use refund instead."
                    : "Payment already in terminal state: " + payment.getStatus();
            log.warn("[PaymentService] Cancel forbidden for paymentId {} ({})", paymentId, payment.getStatus());
            throw new BadRequestException(message);
        }

        log.debug("[PaymentService] Calling Midtrans cancel endpoint for Order: {}", payment.getOrderId());
        try {
            gatewayClient.cancelTransaction(payment);
        } catch (Exception gatewayEx) {
            // Snap-only / already-gone charges: still mark CANCELLED locally so a later
            // Midtrans "expire" webhook cannot send PAYMENT_EXPIRED after user cancel.
            if (isInternalRequest()) {
                log.warn("[PaymentService] Gateway cancel failed for paymentId {} (continuing locally): {}",
                        paymentId, gatewayEx.getMessage());
            } else {
                throw gatewayEx instanceof RuntimeException runtimeEx
                        ? runtimeEx
                        : new BadRequestException("Failed to cancel Midtrans transaction: " + gatewayEx.getMessage());
            }
        }

        try {
            Payment updated = self.completeCancel(paymentId);

            try {
                bookingPaymentSyncService.sync(updated, PaymentStatus.CANCELLED);
            } catch (Exception e) {
                log.warn("[PaymentService] Booking sync skipped after cancel (booking: {}): {}",
                        updated.getBookingId(), e.getMessage());
            }

            return paymentMapper.toResponse(updated);
        } catch (Exception ex) {
            log.error(
                    "[PaymentService] FATAL: Midtrans cancel succeeded but DB failed to update for paymentId: {}! Reconciliation required.",
                    paymentId, ex);
            throw new BadRequestException("Failed to update payment status after cancellation in gateway.");
        }
    }

    @Transactional
    public Payment completeCancel(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for cancel: " + paymentId));

        if (isTerminalStatus(payment.getStatus())) {
            log.warn("[PaymentService] Cancel ignored. Payment ID {} already in terminal state: {}",
                    paymentId, payment.getStatus());
            return payment;
        }

        PaymentStatus oldStatus = payment.getStatus();
        payment.setStatus(PaymentStatus.CANCELLED);
        payment.setCancelledAt(LocalDateTime.now());
        payment = paymentRepository.save(payment);

        addEvent(payment, oldStatus, PaymentStatus.CANCELLED, "PAYMENT_CANCELLED",
                "Payment cancelled", null);
        paymentEventPublisher.publish(EventType.PAYMENT_CANCELLED, payment);
        log.info("[PaymentService] Payment ID: {} successfully cancelled in systems.", paymentId);

        return payment;
    }

    @Override
    public PaymentResponse refund(Long paymentId, RefundPaymentRequest request) {
        log.info("[PaymentService] Refund requested for paymentId: {} (Amount: {})", paymentId, request.getAmount());
        // Public refund is staff-only; internal booking-cancel may forward customer JWT.
        if (!isInternalRequest()) {
            requireStaffActor("refund payments");
        }

        Payment payment = getPaymentOrThrow(paymentId);

        if (payment.getStatus() != PaymentStatus.PAID) {
            log.warn("[PaymentService] Refund forbidden. Payment ID: {} is in {} state (expected PAID)", paymentId,
                    payment.getStatus());
            throw new BadRequestException("Only PAID payments can be refunded");
        }

        log.debug("[PaymentService] Calling Midtrans refund endpoint for Order: {}", payment.getOrderId());
        gatewayClient.refundTransaction(payment, request);

        try {
            Payment updated = self.completeRefund(paymentId, request);

            try {
                bookingPaymentSyncService.sync(updated, PaymentStatus.REFUNDED);
            } catch (Exception e) {
                log.warn("[PaymentService] Booking sync skipped after refund (booking: {}): {}",
                        updated.getBookingId(), e.getMessage());
            }

            return paymentMapper.toResponse(updated);
        } catch (Exception ex) {
            log.error(
                    "[PaymentService] FATAL: Midtrans refund succeeded but DB failed to update for paymentId: {}! Reconciliation required.",
                    paymentId, ex);
            throw new BadRequestException("Failed to update payment status after refund in gateway.");
        }
    }

    @Transactional
    public Payment completeRefund(Long paymentId, RefundPaymentRequest request) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for refund: " + paymentId));

        if (payment.getStatus() == PaymentStatus.REFUNDED) {
            log.warn("[PaymentService] Refund ignored. Payment ID {} already REFUNDED", paymentId);
            return payment;
        }
        if (isTerminalStatus(payment.getStatus()) && payment.getStatus() != PaymentStatus.PAID) {
            log.warn("[PaymentService] Refund ignored. Payment ID {} already in terminal state: {}",
                    paymentId, payment.getStatus());
            return payment;
        }
        if (payment.getStatus() != PaymentStatus.PAID) {
            throw new BadRequestException("Only PAID payments can be refunded");
        }

        PaymentStatus oldStatus = payment.getStatus();
        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setRefundedAt(LocalDateTime.now());
        payment = paymentRepository.save(payment);

        addEvent(payment, oldStatus, PaymentStatus.REFUNDED, "PAYMENT_REFUNDED",
                request.getReason() != null ? request.getReason() : "Refund processed", toJson(request));
        log.info("[PaymentService] Payment ID: {} successfully refunded.", paymentId);

        paymentEventPublisher.publish(EventType.REFUND_SUCCESS, payment);

        return payment;
    }

    @Override
    public PaymentResponse expire(Long paymentId) {
        log.info("[PaymentService] Expire requested for paymentId: {}", paymentId);

        Payment updated = self.completeExpire(paymentId);

        try {
            bookingPaymentSyncService.sync(updated, PaymentStatus.EXPIRED);
        } catch (Exception e) {
            log.warn("[PaymentService] Booking sync skipped after expire (booking: {}): {}",
                    updated.getBookingId(), e.getMessage());
        }

        return paymentMapper.toResponse(updated);
    }

    @Transactional
    public Payment completeExpire(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for expire: " + paymentId));

        if (isTerminalStatus(payment.getStatus())) {
            log.warn("[PaymentService] Expire ignored. Payment ID {} already in terminal state: {}",
                    paymentId, payment.getStatus());
            return payment;
        }

        PaymentStatus oldStatus = payment.getStatus();
        payment.setStatus(PaymentStatus.EXPIRED);
        payment.setExpiredAt(LocalDateTime.now());
        payment = paymentRepository.save(payment);

        addEvent(payment, oldStatus, PaymentStatus.EXPIRED, "PAYMENT_EXPIRED", "Payment expired", null);
        log.info("[PaymentService] Payment ID: {} set to EXPIRED.", paymentId);

        if (isBookingAlreadyCancelled(payment.getBookingId())) {
            log.info("[PaymentService] Suppressing PAYMENT_EXPIRED for paymentId {} (booking {} already cancelled)",
                    paymentId, payment.getBookingId());
        } else {
            paymentEventPublisher.publish(EventType.PAYMENT_EXPIRED, payment);
        }

        return payment;
    }

    private boolean isBookingAlreadyCancelled(Long bookingId) {
        if (bookingId == null) {
            return false;
        }
        try {
            BookingSnapshotResponse booking = bookingInternalClient.getBookingById(bookingId);
            if (booking == null || booking.getStatus() == null) {
                return false;
            }
            String status = booking.getStatus().trim().toUpperCase();
            return "CANCELLED".equals(status);
        } catch (Exception ex) {
            log.warn("[PaymentService] Could not check booking {} status for expire suppression: {}",
                    bookingId, ex.getMessage());
            return false;
        }
    }

    private Payment getPaymentOrThrow(Long paymentId) {
        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id: " + paymentId));
    }

    private PaymentStatus resolvePaymentStatus(String transactionStatus) {
        if (transactionStatus == null) {
            return PaymentStatus.PENDING;
        }

        return switch (transactionStatus.toLowerCase()) {
            case "settlement", "capture" -> PaymentStatus.PAID;
            case "pending" -> PaymentStatus.PENDING;
            case "expire" -> PaymentStatus.EXPIRED;
            case "cancel", "deny" -> PaymentStatus.CANCELLED;
            case "refund", "partial_refund" -> PaymentStatus.REFUNDED;
            default -> PaymentStatus.FAILED;
        };
    }

    private void applyStatusTimestamps(Payment payment, PaymentStatus newStatus, PaymentWebhookRequest request) {
        if (newStatus == PaymentStatus.PAID) {
            payment.setPaidAt(LocalDateTime.now());
        } else if (newStatus == PaymentStatus.EXPIRED) {
            payment.setExpiredAt(LocalDateTime.now());
        } else if (newStatus == PaymentStatus.CANCELLED) {
            payment.setCancelledAt(LocalDateTime.now());
        } else if (newStatus == PaymentStatus.REFUNDED) {
            payment.setRefundedAt(LocalDateTime.now());
        }
    }

    private void addEvent(Payment payment,
            PaymentStatus from,
            PaymentStatus to,
            String eventType,
            String message,
            String rawPayload) {
        PaymentEvent event = PaymentEvent.builder()
                .payment(payment)
                .fromStatus(from != null ? from.name() : null)
                .toStatus(to.name())
                .eventType(eventType)
                .message(message)
                .rawPayload(rawPayload)
                .build();

        payment.getEvents().add(event);
        paymentEventRepository.save(event);
    }

    private String generatePaymentCode() {
        String datePart = java.time.LocalDate.now().toString().replace("-", "");
        String randomPart = UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        return "PAY-" + datePart + "-" + randomPart;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            return null;
        }
    }

    private boolean isTerminalStatus(PaymentStatus status) {
        return status == PaymentStatus.PAID
                || status == PaymentStatus.CANCELLED
                || status == PaymentStatus.EXPIRED
                || status == PaymentStatus.REFUNDED;
    }

    private void validatePaymentOwnership(Payment payment) {
        validatePaymentOwnership(payment, requireAuthenticatedPrincipal());
    }

    private void validatePaymentOwnership(Payment payment, UserPrincipal principal) {
        if ("CUSTOMER".equalsIgnoreCase(principal.getRole())
                && !payment.getUserId().equals(principal.getUserId())) {
            log.warn(
                    "[PaymentService] Security Alert: User ID {} (CUSTOMER) attempted unauthorized access to Payment ID {} owned by User ID {}",
                    principal.getUserId(), payment.getId(), payment.getUserId());
            throw new AccessDeniedException("You are not authorized to access this payment");
        }
    }

    private UserPrincipal requireAuthenticatedPrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("User is not authenticated");
        }
        Object principalObj = authentication.getPrincipal();
        if (!(principalObj instanceof UserPrincipal principal)) {
            log.warn("[PaymentService] Authentication principal is not UserPrincipal: {}", principalObj);
            throw new AccessDeniedException("Invalid authentication details");
        }
        return principal;
    }

    private void requireStaffActor(String action) {
        UserPrincipal principal = requireAuthenticatedPrincipal();
        String role = principal.getRole();
        if ("ADMIN".equalsIgnoreCase(role) || "RECEPTIONIST".equalsIgnoreCase(role)) {
            return;
        }
        throw new AccessDeniedException("Only staff can " + action);
    }

    private boolean isInternalRequest() {
        var attributes = org.springframework.web.context.request.RequestContextHolder.getRequestAttributes();
        if (!(attributes instanceof org.springframework.web.context.request.ServletRequestAttributes servletAttrs)) {
            return false;
        }
        String uri = servletAttrs.getRequest().getRequestURI();
        return uri != null && uri.contains("/api/internal/");
    }

    private BookingSnapshotResponse loadBookingOrThrow(Long bookingId) {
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

    private void authorizePaymentCreate(UserPrincipal actor, BookingSnapshotResponse booking) {
        if ("CUSTOMER".equalsIgnoreCase(actor.getRole())
                && !booking.getUserId().equals(actor.getUserId())) {
            log.warn(
                    "[PaymentService] Security Alert: User ID {} (CUSTOMER) attempted to pay booking {} owned by User ID {}",
                    actor.getUserId(), booking.getId(), booking.getUserId());
            throw new AccessDeniedException("You are not authorized to pay for this booking");
        }

        String bookingStatus = normalize(booking.getStatus());
        if (!PAYABLE_BOOKING_STATUSES.contains(bookingStatus)) {
            throw new BadRequestException("Booking status " + booking.getStatus() + " cannot be paid");
        }

        String paymentStatus = normalize(booking.getPaymentStatus());
        if (!PAYABLE_PAYMENT_STATUSES.contains(paymentStatus)) {
            throw new BadRequestException(
                    "Booking payment status " + booking.getPaymentStatus() + " cannot accept a new payment");
        }
    }

    /**
     * Trust booking-service as source of truth for identity and money fields.
     * Client may still supply customer contact details for Midtrans.
     */
    private void hydrateRequestFromBooking(CreatePaymentRequest request, BookingSnapshotResponse booking) {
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

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }

}

package com.payment_service.payment.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.common.security.jwt.UserPrincipal;
import com.payment_service.client.dto.BookingSnapshotResponse;
import com.payment_service.exception.BadRequestException;
import com.payment_service.exception.GatewayTransactionNotFoundException;
import com.payment_service.exception.WebhookProcessingException;
import com.payment_service.payment.dto.CreatePaymentRequest;
import com.payment_service.payment.dto.CreatePaymentResponse;
import com.payment_service.payment.dto.PaymentResponse;
import com.payment_service.payment.dto.PaymentWebhookRequest;
import com.payment_service.payment.dto.RefundPaymentRequest;
import com.payment_service.payment.gateway.PaymentGatewayClient;
import com.payment_service.payment.gateway.PaymentGatewayTransactionResult;
import com.payment_service.payment.integration.BookingPaymentSyncService;
import com.payment_service.payment.mapper.PaymentMapper;
import com.payment_service.payment.models.Payment;
import com.payment_service.payment.models.PaymentStatus;
import com.payment_service.payment.repository.PaymentRepository;
import com.payment_service.security.MidtransSignatureVerifier;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Orchestrates payment API flows. State mutations live in {@link PaymentMutationService}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentMapper paymentMapper;
    private final PaymentGatewayClient gatewayClient;
    private final MidtransSignatureVerifier signatureVerifier;
    private final BookingPaymentSyncService bookingPaymentSyncService;
    private final PaymentMutationService mutationService;
    private final PaymentAccessGuard accessGuard;
    private final PaymentBookingSupport bookingSupport;

    @Override
    public CreatePaymentResponse create(CreatePaymentRequest request) {
        UserPrincipal actor = accessGuard.requireAuthenticatedPrincipal();
        BookingSnapshotResponse booking = bookingSupport.loadBookingOrThrow(request.getBookingId());
        bookingSupport.authorizePaymentCreate(actor, booking);
        bookingSupport.hydrateRequestFromBooking(request, booking);

        log.info("[PaymentService] Initiating payment creation for bookingId: {} by userId={} role={} (Total: {})",
                request.getBookingId(), actor.getUserId(), actor.getRole(), request.getAmount());

        Payment payment = mutationService.registerInitialPayment(request, actor);
        if (payment.getStatus() != PaymentStatus.PENDING) {
            return paymentMapper.toCreateResponse(payment);
        }
        if (payment.getSnapToken() != null && !payment.getSnapToken().isBlank()) {
            return paymentMapper.toCreateResponse(payment);
        }

        String orderId = payment.getOrderId();
        try {
            log.debug("[PaymentService] Calling Midtrans gateway client to register order session: {}", orderId);
            PaymentGatewayTransactionResult gatewayResult = gatewayClient.createTransaction(payment, request);
            payment = mutationService.completePaymentSuccessful(payment.getId(), gatewayResult);
            syncQuietly(payment, PaymentStatus.PENDING, "payment create");
            return paymentMapper.toCreateResponse(payment);
        } catch (Exception ex) {
            log.error("[PaymentService] FATAL: Midtrans gateway creation failed for order ID: {}!", orderId, ex);
            mutationService.completePaymentFailed(payment.getId(), ex.getMessage());
            throw new BadRequestException("Failed to create Midtrans payment session: " + ex.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getById(Long paymentId) {
        Payment payment = mutationService.getByIdOrThrow(paymentId);
        accessGuard.validatePaymentOwnership(payment);
        return paymentMapper.toResponse(payment);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getByBookingId(Long bookingId) {
        Payment payment = mutationService.getByBookingIdOrThrow(bookingId);
        accessGuard.validatePaymentOwnership(payment);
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
        validateWebhookRequest(request);
        log.info("[PaymentService] Starting webhook handler for Order ID: {}", request.getOrderId());

        Payment payment = mutationService.getByOrderIdOrNull(request.getOrderId());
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

        PaymentStatus incomingStatus = mutationService.resolvePaymentStatus(request.getTransactionStatus());
        PaymentStatus currentStatus = payment.getStatus();
        log.info("[PaymentService] Parsed incoming status for Order ID: {} -> {}, Current status in DB: {}",
                request.getOrderId(), incomingStatus, currentStatus);

        if (currentStatus == incomingStatus || mutationService.isTerminalStatus(currentStatus)) {
            log.info("[PaymentService] Ignoring webhook for Order ID {} (current={}, incoming={})",
                    request.getOrderId(), currentStatus, incomingStatus);
            return paymentMapper.toResponse(payment);
        }

        Payment updated = mutationService.applyWebhook(payment.getId(), request, incomingStatus);
        syncQuietly(updated, incomingStatus, "webhook");
        return paymentMapper.toResponse(updated);
    }

    @Override
    public PaymentResponse syncStatusFromGateway(Long paymentId) {
        Payment payment = mutationService.getPaymentOrThrow(paymentId);
        accessGuard.validatePaymentOwnership(payment);

        if (mutationService.isTerminalStatus(payment.getStatus())) {
            log.info("[PaymentService] Skipping gateway status sync for paymentId {} (already {})",
                    paymentId, payment.getStatus());
            return paymentMapper.toResponse(payment);
        }

        log.info("[PaymentService] Actively polling Midtrans for status of paymentId: {} (order: {})",
                paymentId, payment.getOrderId());
        PaymentWebhookRequest statusResult;
        try {
            statusResult = gatewayClient.checkStatus(payment);
        } catch (GatewayTransactionNotFoundException ex) {
            // The guest has the payment page open but has not chosen a method yet.
            // Reporting the current (still pending) payment keeps the checkout
            // screen honest; answering 502 made every unpaid booking look broken.
            log.info("[PaymentService] Gateway has no transaction yet for paymentId {}; leaving it {}",
                    paymentId, payment.getStatus());
            return paymentMapper.toResponse(payment);
        }
        return handleWebhook(statusResult);
    }

    @Override
    public PaymentResponse cancel(Long paymentId) {
        log.info("[PaymentService] Manual cancel requested for paymentId: {}", paymentId);
        Payment payment = mutationService.getPaymentOrThrow(paymentId);
        if (!accessGuard.isInternalRequest()) {
            accessGuard.validatePaymentOwnership(payment);
        }

        if (mutationService.isTerminalStatus(payment.getStatus())) {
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
            if (accessGuard.isInternalRequest()) {
                log.warn("[PaymentService] Gateway cancel failed for paymentId {} (continuing locally): {}",
                        paymentId, gatewayEx.getMessage());
            } else {
                throw gatewayEx instanceof RuntimeException runtimeEx
                        ? runtimeEx
                        : new BadRequestException("Failed to cancel Midtrans transaction: " + gatewayEx.getMessage());
            }
        }

        try {
            Payment updated = mutationService.completeCancel(paymentId);
            syncQuietly(updated, PaymentStatus.CANCELLED, "cancel");
            return paymentMapper.toResponse(updated);
        } catch (Exception ex) {
            log.error(
                    "[PaymentService] FATAL: Midtrans cancel succeeded but DB failed to update for paymentId: {}! Reconciliation required.",
                    paymentId, ex);
            throw new BadRequestException("Failed to update payment status after cancellation in gateway.");
        }
    }

    /**
     * Refunds a PAID payment via Midtrans.
     * <ul>
     *   <li><b>Internal</b> ({@code /api/internal/...}): used by booking cancel; no booking-status guard
     *       (booking may still be active until refund sync sets CANCELLED).</li>
     *   <li><b>Staff</b> ({@code /api/payments/.../refund}): booking must already be CANCELLED/EXPIRED/NO_SHOW,
     *       unless ADMIN sends {@code force=true} with a reason.</li>
     * </ul>
     */
    @Override
    public PaymentResponse refund(Long paymentId, RefundPaymentRequest request) {
        log.info("[PaymentService] Refund requested for paymentId: {} (Amount: {})", paymentId, request.getAmount());
        boolean internal = accessGuard.isInternalRequest();
        UserPrincipal staffActor = null;
        if (!internal) {
            staffActor = accessGuard.requireStaffActor("refund payments");
        }

        Payment payment = mutationService.getPaymentOrThrow(paymentId);
        if (!internal) {
            accessGuard.validatePaymentOwnership(payment, staffActor);
        }
        if (payment.getStatus() != PaymentStatus.PAID) {
            log.warn("[PaymentService] Refund forbidden. Payment ID: {} is in {} state (expected PAID)", paymentId,
                    payment.getStatus());
            throw new BadRequestException("Only PAID payments can be refunded");
        }

        if (!internal) {
            BookingSnapshotResponse booking = bookingSupport.loadBookingOrThrow(payment.getBookingId());
            bookingSupport.assertStaffRefundAllowed(
                    booking,
                    request.getForce(),
                    request.getReason(),
                    staffActor.getRole());
        }

        log.debug("[PaymentService] Calling Midtrans refund endpoint for Order: {}", payment.getOrderId());
        gatewayClient.refundTransaction(payment, request);

        try {
            Payment updated = mutationService.completeRefund(paymentId, request);
            syncQuietly(updated, PaymentStatus.REFUNDED, "refund");
            return paymentMapper.toResponse(updated);
        } catch (Exception ex) {
            log.error(
                    "[PaymentService] FATAL: Midtrans refund succeeded but DB failed to update for paymentId: {}! Reconciliation required.",
                    paymentId, ex);
            throw new BadRequestException("Failed to update payment status after refund in gateway.");
        }
    }

    @Override
    public PaymentResponse expire(Long paymentId) {
        log.info("[PaymentService] Expire requested for paymentId: {}", paymentId);
        Payment updated = mutationService.completeExpire(paymentId);
        syncQuietly(updated, PaymentStatus.EXPIRED, "expire");
        return paymentMapper.toResponse(updated);
    }

    private void validateWebhookRequest(PaymentWebhookRequest request) {
        if (request == null) {
            throw new WebhookProcessingException("Webhook payload is required");
        }
        if (request.getOrderId() == null || request.getOrderId().isBlank()) {
            throw new WebhookProcessingException("order_id is required");
        }
        if (request.getStatusCode() == null || request.getGrossAmount() == null || request.getSignatureKey() == null) {
            throw new WebhookProcessingException("Missing required webhook fields");
        }
    }

    private void syncQuietly(Payment payment, PaymentStatus status, String action) {
        try {
            bookingPaymentSyncService.sync(payment, status);
        } catch (Exception e) {
            log.warn("[PaymentService] Booking sync skipped after {} (booking: {}): {}",
                    action, payment.getBookingId(), e.getMessage());
        }
    }
}

package com.payment_service.payment.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.common.messaging.EventType;
import com.common.security.jwt.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.payment_service.event.PaymentEventPublisher;
import com.payment_service.exception.BadRequestException;
import com.payment_service.exception.ResourceNotFoundException;
import com.payment_service.payment.dto.CreatePaymentRequest;
import com.payment_service.payment.dto.PaymentWebhookRequest;
import com.payment_service.payment.dto.RefundPaymentRequest;
import com.payment_service.payment.gateway.PaymentGatewayTransactionResult;
import com.payment_service.payment.mapper.PaymentMapper;
import com.payment_service.payment.models.Payment;
import com.payment_service.payment.models.PaymentEvent;
import com.payment_service.payment.models.PaymentStatus;
import com.payment_service.payment.repository.PaymentEventRepository;
import com.payment_service.payment.repository.PaymentRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Transactional payment state mutations and domain-event writes.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentMutationService {

    private final PaymentRepository paymentRepository;
    private final PaymentEventRepository paymentEventRepository;
    private final PaymentMapper paymentMapper;
    private final ObjectMapper objectMapper;
    private final PaymentEventPublisher paymentEventPublisher;
    private final PaymentAccessGuard accessGuard;
    private final PaymentBookingSupport bookingSupport;

    @Transactional
    public Payment registerInitialPayment(CreatePaymentRequest request, UserPrincipal actor) {
        Optional<Payment> existingOpt = paymentRepository.findByBookingId(request.getBookingId());
        if (existingOpt.isPresent()) {
            Payment existing = existingOpt.get();
            accessGuard.validatePaymentOwnership(existing, actor);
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
        Payment payment = paymentMapper.toEntity(request, paymentCode, paymentCode);
        return paymentRepository.save(payment);
    }

    @Transactional
    public Payment completePaymentSuccessful(Long paymentId, PaymentGatewayTransactionResult gatewayResult) {
        Payment payment = getPaymentOrThrow(paymentId, "completion");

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
        payment.setStatus(incomingStatus);

        if (request.getFailureReason() != null) {
            payment.setFailureReason(request.getFailureReason());
        }

        applyStatusTimestamps(payment, incomingStatus);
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

    @Transactional
    public Payment completeCancel(Long paymentId) {
        Payment payment = getPaymentOrThrow(paymentId, "cancel");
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

    @Transactional
    public Payment completeRefund(Long paymentId, RefundPaymentRequest request) {
        Payment payment = getPaymentOrThrow(paymentId, "refund");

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

    @Transactional
    public Payment completeExpire(Long paymentId) {
        Payment payment = getPaymentOrThrow(paymentId, "expire");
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

        if (bookingSupport.isBookingAlreadyCancelled(payment.getBookingId())) {
            log.info("[PaymentService] Suppressing PAYMENT_EXPIRED for paymentId {} (booking {} already cancelled)",
                    paymentId, payment.getBookingId());
        } else {
            paymentEventPublisher.publish(EventType.PAYMENT_EXPIRED, payment);
        }
        return payment;
    }

    public Payment getPaymentOrThrow(Long paymentId) {
        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id: " + paymentId));
    }

    public Payment getByOrderIdOrNull(String orderId) {
        return paymentRepository.findByOrderId(orderId).orElse(null);
    }

    public Payment getByIdOrThrow(Long paymentId) {
        return getPaymentOrThrow(paymentId);
    }

    public Payment getByBookingIdOrThrow(Long bookingId) {
        return paymentRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for booking id: " + bookingId));
    }

    public boolean isTerminalStatus(PaymentStatus status) {
        return status == PaymentStatus.PAID
                || status == PaymentStatus.CANCELLED
                || status == PaymentStatus.EXPIRED
                || status == PaymentStatus.REFUNDED;
    }

    public PaymentStatus resolvePaymentStatus(String transactionStatus) {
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

    /**
     * PENDING is intentionally silent here: the customer already got a
     * PAYMENT_CREATED notification when the transaction was opened.
     * EXPIRED is also silent when the booking was already user-cancelled.
     */
    private Optional<EventType> resolveWebhookEventType(PaymentStatus status, Long bookingId) {
        if (status == PaymentStatus.EXPIRED && bookingSupport.isBookingAlreadyCancelled(bookingId)) {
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

    private Payment getPaymentOrThrow(Long paymentId, String action) {
        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment not found for " + action + ": " + paymentId));
    }

    private void applyStatusTimestamps(Payment payment, PaymentStatus newStatus) {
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

    private void addEvent(
            Payment payment,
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
        String datePart = LocalDate.now().toString().replace("-", "");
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
}

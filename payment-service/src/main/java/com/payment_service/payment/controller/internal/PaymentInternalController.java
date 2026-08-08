package com.payment_service.payment.controller.internal;

import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.payment_service.exception.ResourceNotFoundException;
import com.payment_service.payment.dto.InternalPaymentResponse;
import com.payment_service.payment.dto.PaymentResponse;
import com.payment_service.payment.dto.RefundPaymentRequest;
import com.payment_service.payment.models.Payment;
import com.payment_service.payment.repository.PaymentRepository;
import com.payment_service.payment.service.PaymentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Service-to-service payment lookups and money-moving actions (cancel unpaid /
 * refund paid) protected by {@code X-Internal-Token}.
 */
@RestController
@RequestMapping("/api/internal/payments")
@RequiredArgsConstructor
public class PaymentInternalController {

    private final PaymentRepository paymentRepository;
    private final PaymentService paymentService;

    @GetMapping("/{paymentId}")
    @Transactional(readOnly = true)
    public ResponseEntity<InternalPaymentResponse> getPaymentById(@PathVariable Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id: " + paymentId));
        return ResponseEntity.ok(toResponse(payment));
    }

    @GetMapping("/by-booking/{bookingId}")
    @Transactional(readOnly = true)
    public ResponseEntity<InternalPaymentResponse> getPaymentByBookingId(@PathVariable Long bookingId) {
        Payment payment = paymentRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for booking id: " + bookingId));
        return ResponseEntity.ok(toResponse(payment));
    }

    @PostMapping("/{paymentId}/cancel")
    public ResponseEntity<PaymentResponse> cancel(@PathVariable Long paymentId) {
        return ResponseEntity.ok(paymentService.cancel(paymentId));
    }

    @PostMapping("/{paymentId}/refund")
    public ResponseEntity<PaymentResponse> refund(
            @PathVariable Long paymentId,
            @Valid @RequestBody(required = false) RefundPaymentRequest request
    ) {
        RefundPaymentRequest safeRequest = request != null ? request : new RefundPaymentRequest();
        return ResponseEntity.ok(paymentService.refund(paymentId, safeRequest));
    }

    private InternalPaymentResponse toResponse(Payment payment) {
        return InternalPaymentResponse.builder()
                .id(payment.getId())
                .paymentCode(payment.getPaymentCode())
                .bookingId(payment.getBookingId())
                .bookingCode(payment.getBookingCode())
                .userId(payment.getUserId())
                .hotelId(payment.getHotelId())
                .roomId(payment.getRoomId())
                .paymentMethod(payment.getPaymentMethod())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(payment.getStatus())
                .paidAt(payment.getPaidAt())
                .build();
    }
}

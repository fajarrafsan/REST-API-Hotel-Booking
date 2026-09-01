package com.payment_service.payment.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.payment_service.common.ApiResponse;
import com.payment_service.common.ResponseFactory;
import com.payment_service.exception.InvalidSignatureException;
import com.payment_service.exception.WebhookProcessingException;
import com.payment_service.payment.dto.CreatePaymentRequest;
import com.payment_service.payment.dto.CreatePaymentResponse;
import com.payment_service.payment.dto.PaymentResponse;
import com.payment_service.payment.dto.PaymentWebhookRequest;
import com.payment_service.payment.dto.RefundPaymentRequest;
import com.payment_service.payment.dto.WebhookAckResponse;
import com.payment_service.payment.service.PaymentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

        private final PaymentService paymentService;

        @PostMapping
        public ResponseEntity<ApiResponse<CreatePaymentResponse>> create(
                        @Valid @RequestBody CreatePaymentRequest request) {
                log.info("[PaymentController] Received payment creation request for bookingId: {} (amount: {})",
                                request.getBookingId(), request.getAmount());
                CreatePaymentResponse response = paymentService.create(request);
                log.info("[PaymentController] Cashier transaction created successfully for bookingId: {} -> paymentCode: {}",
                                request.getBookingId(), response.getPaymentCode());
                return ResponseFactory.created("Payment created successfully", response);
        }

        @GetMapping("/{paymentId}")
        public ResponseEntity<ApiResponse<PaymentResponse>> getById(@PathVariable Long paymentId) {
                log.info("[PaymentController] REST request to fetch payment ID: {}", paymentId);
                PaymentResponse response = paymentService.getById(paymentId);
                log.info("[PaymentController] Successfully retrieved payment ID: {}", paymentId);
                return ResponseFactory.ok("Payment retrieved successfully", response);
        }

        @GetMapping("/booking/{bookingId}")
        public ResponseEntity<ApiResponse<PaymentResponse>> getByBookingId(@PathVariable Long bookingId) {
                log.info("[PaymentController] REST request to fetch payment for booking ID: {}", bookingId);
                PaymentResponse response = paymentService.getByBookingId(bookingId);
                log.info("[PaymentController] Successfully retrieved payment for booking ID: {}", bookingId);
                return ResponseFactory.ok("Payment retrieved successfully", response);
        }

        @PostMapping("/{paymentId}/sync-status")
        public ResponseEntity<ApiResponse<PaymentResponse>> syncStatus(@PathVariable Long paymentId) {
                log.info("[PaymentController] Request to sync payment status from gateway for paymentId: {}", paymentId);
                PaymentResponse response = paymentService.syncStatusFromGateway(paymentId);
                log.info("[PaymentController] Synced status for paymentId: {} -> {}", paymentId, response.getStatus());
                return ResponseFactory.ok("Payment status synced successfully", response);
        }

        @PostMapping("/webhook")
        public ResponseEntity<WebhookAckResponse> webhook(@RequestBody PaymentWebhookRequest request) {
                log.info("[PaymentController] Received Midtrans webhook callback. OrderId: {}, Status: {}",
                                request.getOrderId(), request.getTransactionStatus());
                try {
                        paymentService.handleWebhook(request);
                        log.info("[PaymentController] Webhook approved and processed successfully for OrderId: {}",
                                        request.getOrderId());
                        return ResponseEntity.ok(
                                        WebhookAckResponse.builder()
                                                        .status("PROCESSED")
                                                        .message("Webhook processed successfully")
                                                        .build());

                } catch (InvalidSignatureException ex) {
                        log.warn("[PaymentController] Rejected webhook due to sign mismatch for OrderId: {} -> Exception: {}",
                                        request.getOrderId(), ex.getMessage());
                        return ResponseEntity.badRequest().body(
                                        WebhookAckResponse.builder()
                                                        .status("INVALID_SIGNATURE")
                                                        .message(ex.getMessage())
                                                        .build());

                } catch (WebhookProcessingException ex) {
                        log.warn("[PaymentController] Webhook parsed but ignored for OrderId: {} -> Reason: {}",
                                        request.getOrderId(), ex.getMessage());
                        return ResponseEntity.ok(
                                        WebhookAckResponse.builder()
                                                        .status("IGNORED")
                                                        .message(ex.getMessage())
                                                        .build());

                } catch (Exception ex) {
                        log.error("[PaymentController] Internal engine error processing webhook for OrderId: {}",
                                        request.getOrderId(), ex);
                        return ResponseEntity.internalServerError().body(
                                        WebhookAckResponse.builder()
                                                        .status("ERROR")
                                                        .message("Unexpected error while processing webhook")
                                                        .build());
                }
        }

        @PostMapping("/{paymentId}/cancel")
        @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'CUSTOMER')")
        public ResponseEntity<ApiResponse<PaymentResponse>> cancel(@PathVariable Long paymentId) {
                log.info("[PaymentController] Request received to cancel payment for ID: {}", paymentId);
                PaymentResponse response = paymentService.cancel(paymentId);
                log.info("[PaymentController] Payment ID: {} has been cancelled.", paymentId);
                return ResponseFactory.ok("Payment cancelled successfully", response);
        }

        @PostMapping("/{paymentId}/refund")
        public ResponseEntity<ApiResponse<PaymentResponse>> refund(
                        @PathVariable Long paymentId,
                        @RequestBody(required = false) RefundPaymentRequest request) {
                log.info("[PaymentController] Request received to refund payment for ID: {}", paymentId);
                RefundPaymentRequest safeRequest = request != null ? request : RefundPaymentRequest.builder().build();
                PaymentResponse response = paymentService.refund(paymentId, safeRequest);
                log.info("[PaymentController] Payment ID: {} has been refunded.", paymentId);
                return ResponseFactory.ok("Payment refunded successfully", response);
        }

}

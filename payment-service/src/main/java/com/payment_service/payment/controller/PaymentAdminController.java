package com.payment_service.payment.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.payment_service.common.ApiResponse;
import com.payment_service.common.ResponseFactory;
import com.payment_service.payment.dto.PaymentResponse;
import com.payment_service.payment.service.PaymentService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/admin/payments")
@RequiredArgsConstructor
public class PaymentAdminController {

    private final PaymentService paymentService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> getAll(
            @RequestParam(required = false) String status
    ) {
        log.info("[PaymentAdminController] REST request to fetch all payments. Status filter: {}", status);
        List<PaymentResponse> response;
        if (status != null && !status.isBlank()) {
            response = paymentService.getByStatus(status);
        } else {
            response = paymentService.getAll();
        }
        log.info("[PaymentAdminController] Successfully retrieved {} payments", response.size());
        return ResponseFactory.ok("Payments retrieved successfully", response);
    }

    @PostMapping("/{paymentId}/expire")
    public ResponseEntity<ApiResponse<PaymentResponse>> expire(@PathVariable Long paymentId) {
        log.info("[PaymentAdminController] Admin manually expiring payment ID: {}", paymentId);
        PaymentResponse response = paymentService.expire(paymentId);
        log.info("[PaymentAdminController] Payment ID: {} manually expired.", paymentId);
        return ResponseFactory.ok("Payment expired successfully", response);
    }
}

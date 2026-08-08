package com.payment_service.payment.service;

import java.util.List;

import com.payment_service.payment.dto.CreatePaymentRequest;
import com.payment_service.payment.dto.CreatePaymentResponse;
import com.payment_service.payment.dto.PaymentResponse;
import com.payment_service.payment.dto.PaymentWebhookRequest;
import com.payment_service.payment.dto.RefundPaymentRequest;

public interface PaymentService {

    CreatePaymentResponse create(CreatePaymentRequest request);

    PaymentResponse getById(Long paymentId);

    PaymentResponse getByBookingId(Long bookingId);

    List<PaymentResponse> getAll();

    List<PaymentResponse> getByStatus(String status);

    PaymentResponse handleWebhook(PaymentWebhookRequest request);

    PaymentResponse cancel(Long paymentId);

    PaymentResponse refund(Long paymentId, RefundPaymentRequest request);

    PaymentResponse expire(Long paymentId);

}

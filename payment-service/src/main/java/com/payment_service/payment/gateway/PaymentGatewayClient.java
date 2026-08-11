package com.payment_service.payment.gateway;

import com.payment_service.payment.dto.CreatePaymentRequest;
import com.payment_service.payment.dto.PaymentWebhookRequest;
import com.payment_service.payment.dto.RefundPaymentRequest;
import com.payment_service.payment.models.Payment;

public interface PaymentGatewayClient {

    PaymentGatewayTransactionResult createTransaction(Payment payment, CreatePaymentRequest request);

    void cancelTransaction(Payment payment);

    void refundTransaction(Payment payment, RefundPaymentRequest request);

    /**
     * Pulls the transaction status directly from Midtrans's Core API (outbound
     * call, no public webhook URL required) — the response shares the exact
     * same field names as a webhook payload, including its signature_key,
     * computed with the same formula, so it can be verified and applied the
     * same way as a real webhook notification.
     */
    PaymentWebhookRequest checkStatus(Payment payment);
}

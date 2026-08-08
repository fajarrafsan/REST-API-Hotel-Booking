package com.payment_service.payment.gateway;

import com.payment_service.payment.dto.CreatePaymentRequest;
import com.payment_service.payment.dto.RefundPaymentRequest;
import com.payment_service.payment.models.Payment;

public interface PaymentGatewayClient {

    PaymentGatewayTransactionResult createTransaction(Payment payment, CreatePaymentRequest request);

    void cancelTransaction(Payment payment);

    void refundTransaction(Payment payment, RefundPaymentRequest request);
}

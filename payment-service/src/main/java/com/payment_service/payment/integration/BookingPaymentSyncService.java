package com.payment_service.payment.integration;

import com.payment_service.payment.models.Payment;
import com.payment_service.payment.models.PaymentStatus;

public interface BookingPaymentSyncService {

    void sync(Payment payment, PaymentStatus paymentStatus);
}

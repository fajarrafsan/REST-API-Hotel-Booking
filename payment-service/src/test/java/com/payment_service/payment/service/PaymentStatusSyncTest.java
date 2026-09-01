package com.payment_service.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import com.payment_service.exception.GatewayTransactionNotFoundException;
import com.payment_service.payment.dto.PaymentResponse;
import com.payment_service.payment.gateway.PaymentGatewayClient;
import com.payment_service.payment.mapper.PaymentMapper;
import com.payment_service.payment.models.Payment;
import com.payment_service.payment.models.PaymentStatus;

/**
 * Polling the gateway before the guest has picked a payment method is normal.
 *
 * <p>Midtrans issues a Snap token immediately but only records a transaction
 * once a method is chosen, so a status check until then answers "Transaction
 * doesn't exist". That used to bubble up as a 502 and the checkout screen —
 * which polls on its own — told every waiting guest "Gagal memeriksa status".
 */
class PaymentStatusSyncTest {

    private final PaymentGatewayClient gatewayClient = mock(PaymentGatewayClient.class);
    private final PaymentMutationService mutationService = mock(PaymentMutationService.class);
    private final PaymentAccessGuard accessGuard = mock(PaymentAccessGuard.class);
    private final PaymentMapper paymentMapper = mock(PaymentMapper.class);

    private final PaymentServiceImpl service = new PaymentServiceImpl(
            null, paymentMapper, gatewayClient, null, null, mutationService, accessGuard, null);

    @Test
    void reportsThePendingPaymentWhenTheGatewayHasNoTransactionYet() {
        Payment payment = new Payment();
        payment.setId(6L);
        payment.setOrderId("PAY-20260830-TEST");
        payment.setStatus(PaymentStatus.PENDING);

        PaymentResponse pending = PaymentResponse.builder().id(6L).status(PaymentStatus.PENDING).build();
        when(mutationService.getPaymentOrThrow(6L)).thenReturn(payment);
        when(mutationService.isTerminalStatus(PaymentStatus.PENDING)).thenReturn(false);
        when(gatewayClient.checkStatus(payment))
                .thenThrow(new GatewayTransactionNotFoundException("Transaction doesn't exist."));
        when(paymentMapper.toResponse(payment)).thenReturn(pending);

        PaymentResponse response = service.syncStatusFromGateway(6L);

        assertThat(response.getStatus()).isEqualTo(PaymentStatus.PENDING);
        verify(accessGuard).validatePaymentOwnership(payment);
        // Nothing was written: an absent gateway transaction is not a state change.
        verify(mutationService, org.mockito.Mockito.never()).applyWebhook(any(), any(), any());
    }

    @Test
    void doesNotCallTheGatewayForAPaymentThatAlreadySettled() {
        Payment payment = new Payment();
        payment.setId(7L);
        payment.setStatus(PaymentStatus.PAID);

        PaymentResponse paid = PaymentResponse.builder().id(7L).status(PaymentStatus.PAID).build();
        when(mutationService.getPaymentOrThrow(7L)).thenReturn(payment);
        when(mutationService.isTerminalStatus(PaymentStatus.PAID)).thenReturn(true);
        when(paymentMapper.toResponse(payment)).thenReturn(paid);

        assertThat(service.syncStatusFromGateway(7L).getStatus()).isEqualTo(PaymentStatus.PAID);
        verifyNoInteractions(gatewayClient);
    }
}

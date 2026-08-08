package com.payment_service.payment.gateway;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentGatewayTransactionResult {
    private String transactionId;
    private String token;
    private String redirectUrl;
    private String rawResponse;
}

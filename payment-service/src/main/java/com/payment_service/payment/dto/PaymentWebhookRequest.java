package com.payment_service.payment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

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
public class PaymentWebhookRequest {

    @JsonProperty("order_id")
    private String orderId;

    @JsonProperty("status_code")
    private String statusCode;

    @JsonProperty("gross_amount")
    private String grossAmount;

    @JsonProperty("transaction_status")
    private String transactionStatus;

    @JsonProperty("transaction_id")
    private String transactionId;

    @JsonProperty("payment_type")
    private String paymentType;

    @JsonProperty("fraud_status")
    private String fraudStatus;

    @JsonProperty("settlement_time")
    private String settlementTime;

    @JsonProperty("expiry_time")
    private String expiryTime;

    @JsonProperty("signature_key")
    private String signatureKey;

    @JsonProperty("failure_reason")
    private String failureReason;
}
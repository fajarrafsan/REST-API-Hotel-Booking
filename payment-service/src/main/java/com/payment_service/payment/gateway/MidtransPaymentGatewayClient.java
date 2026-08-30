package com.payment_service.payment.gateway;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.payment_service.config.MidtransProperties;
import com.payment_service.exception.ExternalServiceException;
import com.payment_service.exception.GatewayTransactionNotFoundException;
import com.payment_service.payment.dto.CreatePaymentRequest;
import com.payment_service.payment.dto.PaymentWebhookRequest;
import com.payment_service.payment.dto.RefundPaymentRequest;
import com.payment_service.payment.models.Payment;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class MidtransPaymentGatewayClient implements PaymentGatewayClient {

    private final MidtransProperties properties;
    private final ObjectMapper objectMapper;

    @Override
    public PaymentGatewayTransactionResult createTransaction(Payment payment, CreatePaymentRequest request) {
        try {
            RestClient client = buildClient(properties.baseUrl());

            Map<String, Object> payload = buildTransactionPayload(payment, request);
            log.info("[Midtrans] Creating Snap transaction for orderId={} amount={}",
                    payment.getOrderId(), request.getAmount());

            String responseBody = client.post()
                    .uri("/snap/v1/transactions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, res) -> {
                        String errorBody = new String(res.getBody().readAllBytes(), StandardCharsets.UTF_8);
                        log.error("[Midtrans] Snap create failed status={} body={}",
                                res.getStatusCode().value(), errorBody);
                        throw new ExternalServiceException(
                                "Midtrans Snap error " + res.getStatusCode().value() + ": " + errorBody);
                    })
                    .body(String.class);

            JsonNode json = parseJson(responseBody);
            String token = getText(json, "token");
            String redirectUrl = getText(json, "redirect_url");
            if (token == null || token.isBlank() || redirectUrl == null || redirectUrl.isBlank()) {
                throw new ExternalServiceException(
                        "Midtrans Snap response missing token/redirect_url: " + responseBody);
            }

            return PaymentGatewayTransactionResult.builder()
                    .transactionId(getText(json, "transaction_id"))
                    .token(token)
                    .redirectUrl(redirectUrl)
                    .rawResponse(responseBody)
                    .build();

        } catch (ExternalServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ExternalServiceException("Failed to create Midtrans transaction: " + ex.getMessage());
        }
    }

    @Override
    public PaymentWebhookRequest checkStatus(Payment payment) {
        try {
            RestClient client = buildClient(properties.apiBaseUrl());

            log.info("[Midtrans] Pulling transaction status for orderId={}", payment.getOrderId());

            String responseBody = client.get()
                    .uri("/v2/{orderId}/status", payment.getOrderId())
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, res) -> {
                        String errorBody = new String(res.getBody().readAllBytes(), StandardCharsets.UTF_8);
                        log.error("[Midtrans] Status check failed status={} body={}",
                                res.getStatusCode().value(), errorBody);
                        throw new ExternalServiceException(
                                "Midtrans status check failed " + res.getStatusCode().value() + ": " + errorBody);
                    })
                    .body(String.class);

            PaymentWebhookRequest result = objectMapper.readValue(responseBody, PaymentWebhookRequest.class);

            // Midtrans answers "transaction not found" with HTTP 200 and an error
            // status_code embedded in the body, not an HTTP error — so a missing
            // order_id is the signal, not the HTTP status.
            if (result.getOrderId() == null || result.getOrderId().isBlank()) {
                // Expected while the guest has a Snap token but has not picked a
                // payment method yet: Midtrans only records a transaction at that
                // point. Distinct from a gateway failure so the checkout screen can
                // keep saying "waiting for payment" instead of "status check failed".
                log.info("[Midtrans] No transaction recorded yet for orderId={} (response: {})",
                        payment.getOrderId(), responseBody);
                throw new GatewayTransactionNotFoundException(
                        "Midtrans has no record of this transaction yet: " + responseBody);
            }

            return result;
        } catch (ExternalServiceException | GatewayTransactionNotFoundException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ExternalServiceException("Failed to check Midtrans transaction status: " + ex.getMessage());
        }
    }

    @Override
    public void cancelTransaction(Payment payment) {
        try {
            RestClient client = buildClient(properties.apiBaseUrl());

            client.post()
                    .uri("/v2/{orderId}/cancel", payment.getOrderId())
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (req, res) -> {
                        // Snap token may exist locally while Core API has no charge yet.
                        if (res.getStatusCode().value() == 404) {
                            log.warn("[Midtrans] Cancel ignored for orderId {} (not found in Core API)",
                                    payment.getOrderId());
                            return;
                        }
                        throw new ExternalServiceException(
                                "Failed to cancel Midtrans transaction: " + res.getStatusCode());
                    })
                    .toBodilessEntity();

        } catch (ExternalServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ExternalServiceException("Failed to cancel Midtrans transaction: " + ex.getMessage());
        }
    }

    @Override
    public void refundTransaction(Payment payment, RefundPaymentRequest request) {
        try {
            RestClient client = buildClient(properties.apiBaseUrl());

            Map<String, Object> payload = buildRefundPayload(request);

            client.post()
                    .uri("/v2/{orderId}/refund", payment.getOrderId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();

        } catch (Exception ex) {
            throw new ExternalServiceException("Failed to refund Midtrans transaction: " + ex.getMessage());
        }
    }

    private RestClient buildClient(String baseUrl) {
        String authHeader = Base64.getEncoder()
                .encodeToString((properties.serverKey() + ":").getBytes(StandardCharsets.UTF_8));

        return RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Basic " + authHeader)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    private Map<String, Object> buildTransactionPayload(Payment payment, CreatePaymentRequest request) {
        Map<String, Object> payload = new LinkedHashMap<>();

        payload.put("transaction_details", Map.of(
                "order_id", payment.getOrderId(),
                "gross_amount", toMidtransAmount(request.getAmount())));

        Map<String, Object> customerDetails = new LinkedHashMap<>();
        customerDetails.put("first_name", request.getCustomerName());

        if (request.getCustomerEmail() != null && !request.getCustomerEmail().isBlank()) {
            customerDetails.put("email", request.getCustomerEmail());
        }

        if (request.getCustomerPhone() != null && !request.getCustomerPhone().isBlank()) {
            customerDetails.put("phone", request.getCustomerPhone());
        }

        payload.put("customer_details", customerDetails);

        return payload;
    }

    private Map<String, Object> buildRefundPayload(RefundPaymentRequest request) {
        Map<String, Object> payload = new LinkedHashMap<>();

        if (request != null) {
            if (request.getAmount() != null) {
                payload.put("amount", toMidtransAmount(request.getAmount()));
            }

            if (request.getReason() != null && !request.getReason().isBlank()) {
                payload.put("reason", request.getReason());
            }
        }

        return payload;
    }

    private JsonNode parseJson(String raw) {
        try {
            return objectMapper.readTree(raw);
        } catch (Exception ex) {
            throw new ExternalServiceException("Failed to parse Midtrans response: " + ex.getMessage());
        }
    }

    private String getText(JsonNode json, String field) {
        JsonNode node = json.get(field);
        return node != null && !node.isNull() ? node.asText() : null;
    }

    private int toMidtransAmount(BigDecimal amount) {
        return amount == null ? 0 : amount.intValueExact();
    }
}

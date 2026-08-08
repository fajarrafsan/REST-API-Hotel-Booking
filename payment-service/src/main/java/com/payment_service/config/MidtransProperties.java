package com.payment_service.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "midtrans")
public record MidtransProperties(
        /**
         * Snap API host (create Snap token), e.g. https://app.sandbox.midtrans.com
         */
        String baseUrl,
        /**
         * Core API host (cancel/refund/status), e.g. https://api.sandbox.midtrans.com
         */
        String apiBaseUrl,
        String serverKey,
        String clientKey) {
}

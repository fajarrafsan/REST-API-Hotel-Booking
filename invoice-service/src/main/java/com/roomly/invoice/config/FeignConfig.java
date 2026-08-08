package com.roomly.invoice.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.roomly.invoice.exception.BadRequestException;
import com.roomly.invoice.exception.ResourceNotFoundException;

import feign.Response;
import feign.codec.ErrorDecoder;
import lombok.extern.slf4j.Slf4j;

/**
 * Maps peer HTTP errors onto invoice-service domain exceptions so callers can
 * treat a missing booking/payment as a business miss rather than a broker
 * failure that would be retried into the DLQ.
 */
@Slf4j
@Configuration
public class FeignConfig {

    @Bean
    public ErrorDecoder invoiceFeignErrorDecoder(ObjectMapper objectMapper) {
        return new InvoiceFeignErrorDecoder(objectMapper);
    }

    private static final class InvoiceFeignErrorDecoder implements ErrorDecoder {

        private final ObjectMapper objectMapper;
        private final ErrorDecoder defaultDecoder = new Default();

        private InvoiceFeignErrorDecoder(ObjectMapper objectMapper) {
            this.objectMapper = objectMapper;
        }

        @Override
        public Exception decode(String methodKey, Response response) {
            String message = extractMessage(response);

            if (response.status() == HttpStatus.NOT_FOUND.value()) {
                return new ResourceNotFoundException(message);
            }
            if (response.status() == HttpStatus.BAD_REQUEST.value()) {
                return new BadRequestException(message);
            }
            if (response.status() == HttpStatus.FORBIDDEN.value()
                    || response.status() == HttpStatus.UNAUTHORIZED.value()) {
                return new BadRequestException(message);
            }

            return defaultDecoder.decode(methodKey, response);
        }

        private String extractMessage(Response response) {
            if (response.body() == null) {
                return "External service error (status " + response.status() + ")";
            }
            try (InputStream body = response.body().asInputStream()) {
                byte[] bytes = body.readAllBytes();
                if (bytes.length == 0) {
                    return "External service error (status " + response.status() + ")";
                }
                JsonNode node = objectMapper.readTree(bytes);
                if (node.hasNonNull("message")) {
                    return node.get("message").asText();
                }
                return new String(bytes, StandardCharsets.UTF_8);
            } catch (IOException ex) {
                log.warn("[FeignError] Failed to parse error body: {}", ex.getMessage());
                return "External service error (status " + response.status() + ")";
            }
        }
    }
}

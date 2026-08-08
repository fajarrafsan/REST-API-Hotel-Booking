package com.booking_service.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;

import com.booking_service.exception.BadRequestException;
import com.booking_service.exception.ResourceNotFoundException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import feign.Response;
import feign.codec.ErrorDecoder;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Configuration
public class CustomFeignErrorDecoder implements ErrorDecoder {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public Exception decode(String methodKey, Response response) {
        String message = extractMessage(response);
        log.warn("[FeignError] {} returned HTTP {}: {}", methodKey, response.status(), message);

        if (response.status() == HttpStatus.NOT_FOUND.value()) {
            return new ResourceNotFoundException(message);
        }
        if (response.status() == HttpStatus.BAD_REQUEST.value()
                || response.status() == HttpStatus.CONFLICT.value()) {
            return new BadRequestException(message);
        }
        if (response.status() == HttpStatus.FORBIDDEN.value()
                || response.status() == HttpStatus.UNAUTHORIZED.value()) {
            return new BadRequestException(message);
        }

        return new RuntimeException(message + " (Status: " + response.status() + ")");
    }

    private String extractMessage(Response response) {
        if (response.body() == null) {
            return "External service error";
        }
        try (InputStream body = response.body().asInputStream()) {
            byte[] bytes = body.readAllBytes();
            if (bytes.length == 0) {
                return "External service error";
            }
            String raw = new String(bytes, StandardCharsets.UTF_8);
            try {
                JsonNode node = objectMapper.readTree(raw);
                if (node.hasNonNull("message")) {
                    return node.get("message").asText();
                }
                if (node.hasNonNull("error")) {
                    return node.get("error").asText();
                }
            } catch (IOException ignored) {
                // fall through to raw body
            }
            return raw.length() > 500 ? raw.substring(0, 500) : raw;
        } catch (IOException e) {
            log.warn("[FeignError] Failed to read Feign error response body: {}", e.getMessage());
            return "External service error";
        }
    }
}

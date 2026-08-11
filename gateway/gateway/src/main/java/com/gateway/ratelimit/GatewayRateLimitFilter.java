package com.gateway.ratelimit;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

@Slf4j
@Component
@RequiredArgsConstructor
public class GatewayRateLimitFilter implements GlobalFilter, Ordered {

    private final GatewayRateLimitProperties properties;
    private final ObjectMapper objectMapper;

    private final ConcurrentHashMap<String, SlidingWindowCounter> unauthCounters = new ConcurrentHashMap<>();

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!properties.isEnabled()) {
            return chain.filter(exchange);
        }

        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        if (isSwaggerOrApiDocs(path)) {
            return chain.filter(exchange);
        }

        // Cek apakah request punya JWT (Authorization header atau cookie)
        if (hasJwt(request)) {
            // Authenticated → tidak di-rate-limit di gateway
            // Service akan handle per-user rate limiting
            return chain.filter(exchange);
        }

        // Unauthenticated → rate limit per IP
        String clientIp = extractClientIp(request);

        SlidingWindowCounter counter = unauthCounters.computeIfAbsent(
                clientIp,
                k -> new SlidingWindowCounter(
                        properties.getMaxRequests(),
                        properties.getWindowSeconds() * 1000L));

        if (!counter.tryConsume()) {
            log.warn("[GatewayRateLimit] Blocked unauthenticated request from {} — limit exceeded", clientIp);
            ServerHttpResponse response = exchange.getResponse();
            response.setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
            response.getHeaders().add("Retry-After", "60");
            response.getHeaders().add("Content-Type", "application/json");

            Map<String, Object> errorBody = new LinkedHashMap<>();
            errorBody.put("timestamp", LocalDateTime.now().toString());
            errorBody.put("status", 429);
            errorBody.put("error", "Too Many Requests");
            errorBody.put("message", "Rate limit exceeded. Please try again later.");
            errorBody.put("errors", null);
            errorBody.put("path", request.getPath().value());

            byte[] body;
            try {
                body = objectMapper.writeValueAsBytes(errorBody);
            } catch (JsonProcessingException e) {
                body = "{\"status\":429,\"error\":\"Too Many Requests\"}".getBytes();
            }
            return response.writeWith(Mono.just(response.bufferFactory().wrap(body)));
        }

        return chain.filter(exchange);
    }

    private boolean isSwaggerOrApiDocs(String path) {
        if (path == null) {
            return false;
        }
        return path.startsWith("/swagger-ui")
                || path.startsWith("/webjars")
                || path.startsWith("/v3/api-docs")
                || path.contains("/v3/api-docs")
                || path.equals("/favicon.ico");
    }

    private boolean hasJwt(ServerHttpRequest request) {
        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return true;
        }

        return request.getCookies().containsKey("access_token");
    }

    private String extractClientIp(ServerHttpRequest request) {
        return Optional.ofNullable(request.getRemoteAddress())
                .map(addr -> addr.getAddress().getHostAddress())
                .orElse("unknown");
    }

    @Scheduled(fixedRate = 300000)
    public void cleanupIdleCounters() {
        long windowMillis = properties.getWindowSeconds() * 1000L;
        unauthCounters.entrySet().removeIf(
                entry -> entry.getValue().isIdle(windowMillis));
        log.debug("[GatewayRateLimit] Cleanup done. Active counters: {}", unauthCounters.size());
    }

    @Override
    public int getOrder() {
        return -1; // Run sebelum route filter
    }
}

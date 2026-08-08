package com.Roomly.hotel_management_system.security.ratelimit;

import java.util.Optional;
import java.util.concurrent.TimeUnit;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.AntPathMatcher;

import com.Roomly.hotel_management_system.security.jwt.CustomUserDetails;

import io.github.bucket4j.Bucket;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class RateLimitService {

    private final ProxyManager<String> rateLimitProxyManager;
    private final RateLimitProperties properties;

    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    public RateLimitResult tryConsume(HttpServletRequest request) {
        if (!properties.isEnabled()) {
            return RateLimitResult.builder()
                    .consumed(true).remainingTokens(-1).retryAfterSeconds(0).build();
        }

        String path = request.getRequestURI();
        if (shouldSkip(path)) {
            return RateLimitResult.builder()
                    .consumed(true).remainingTokens(-1).retryAfterSeconds(0).build();
        }

        RateLimitProperties.Limit limit = resolveLimit(path);
        String key = buildKey(request, path);

        Bucket bucket = rateLimitProxyManager.builder()
                .build(key, () -> toBucketConfiguration(limit));

        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

        if (!probe.isConsumed()) {
            log.warn("[RateLimit] Limit exceeded for key: {}", key);
        }

        return RateLimitResult.builder()
                .consumed(probe.isConsumed())
                .remainingTokens(probe.getRemainingTokens())
                .retryAfterSeconds(TimeUnit.NANOSECONDS.toSeconds(probe.getNanosToWaitForRefill()))
                .build();
    }

    private boolean shouldSkip(String path) {
        return properties.getSkipPaths().stream()
                .anyMatch(skipPath -> pathMatcher.match(skipPath, path));
    }

    private RateLimitProperties.Limit resolveLimit(String path) {
        return properties.getEndpoints().stream()
                .filter(endpoint -> pathMatcher.match(endpoint.getPath(), path))
                .findFirst()
                .map(this::toLimit)
                .orElse(properties.getDefaultLimit());
    }

    private RateLimitProperties.Limit toLimit(RateLimitProperties.EndpointLimit endpoint) {
        RateLimitProperties.Limit limit = new RateLimitProperties.Limit();
        limit.setCapacity(endpoint.getCapacity());
        limit.setRefillTokens(endpoint.getRefillTokens());
        limit.setRefillPeriod(endpoint.getRefillPeriod());
        return limit;
    }

    private String buildKey(HttpServletRequest request, String path) {
        String clientId = resolveClientId(request);
        return "rate_limit:auth:" + path + ":" + clientId;
    }

    private String resolveClientId(HttpServletRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null
                && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof CustomUserDetails principal) {
            return "user:" + principal.getUsername();
        }

        return "ip:" + extractClientIp(request);
    }

    private String extractClientIp(HttpServletRequest request) {
        String remoteAddr = request.getRemoteAddr();
        if (isTrustedProxy(remoteAddr)) {
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }

            String realIp = request.getHeader("X-Real-IP");
            if (realIp != null && !realIp.isBlank()) {
                return realIp.trim();
            }
        }

        return Optional.ofNullable(remoteAddr).orElse("unknown");
    }

    private boolean isTrustedProxy(String ip) {
        return ip != null && (ip.startsWith("172.") ||
                ip.startsWith("10.") ||
                ip.startsWith("192.168.") ||
                ip.equals("127.0.0.1") ||
                ip.equals("::1"));
    }

    private BucketConfiguration toBucketConfiguration(RateLimitProperties.Limit limit) {
        return BucketConfiguration.builder()
                .addLimit(limitBuilder -> limitBuilder
                        .capacity(limit.getCapacity())
                        .refillIntervally(limit.getRefillTokens(), limit.getRefillPeriod()))
                .build();
    }
}

package com.Roomly.hotel_management_system.security.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class InternalTokenFilter extends OncePerRequestFilter {

    private static final String INTERNAL_PATH_PREFIX = "/api/internal/";
    private static final String INTERNAL_TOKEN_HEADER = "X-Internal-Token";

    @Value("${internal.token.secret}")
    private String internalTokenSecret;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(INTERNAL_PATH_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String token = request.getHeader(INTERNAL_TOKEN_HEADER);
        boolean valid = token != null && MessageDigest.isEqual(
                token.getBytes(StandardCharsets.UTF_8),
                internalTokenSecret.getBytes(StandardCharsets.UTF_8));

        if (!valid) {
            log.warn("[InternalTokenFilter] Rejected internal call to {} (missing/invalid token)",
                    request.getRequestURI());
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"message\":\"Invalid internal service token\"}");
            return;
        }
        chain.doFilter(request, response);
    }
}

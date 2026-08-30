package com.Roomly.hotel_management_system.security.config;

import java.io.IOException;
import java.time.LocalDateTime;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import com.Roomly.hotel_management_system.exception.ApiErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Answers a role check that fails inside the security filter chain.
 *
 * <p>Spring's default handler calls {@code sendError(403)}, which makes the
 * container re-dispatch to {@code /error}. That dispatch carries no
 * authentication, so {@link CustomAuthenticationEntryPoint} then overwrote the
 * status with 401 — a caller who was logged in but simply lacked the role got
 * "please login first". Roomly's front end reads 401 as an expired session and
 * signs the user out, so an authorization error used to end the session.
 * Writing the 403 body here keeps the response inside the original request.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CustomAccessDeniedHandler implements AccessDeniedHandler {

        private final ObjectMapper objectMapper;

        @Override
        public void handle(
                        HttpServletRequest request,
                        HttpServletResponse response,
                        AccessDeniedException accessDeniedException)
                        throws IOException, ServletException {

                log.warn("[Auth] Forbidden access attempt. Path: {} | IP: {} | Reason: {}",
                                request.getRequestURI(),
                                request.getRemoteAddr(),
                                accessDeniedException.getMessage());

                response.setStatus(HttpStatus.FORBIDDEN.value());
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.setCharacterEncoding("UTF-8");

                ApiErrorResponse errorResponse = ApiErrorResponse.builder()
                                .timestamp(LocalDateTime.now())
                                .status(HttpStatus.FORBIDDEN.value())
                                .error(HttpStatus.FORBIDDEN.getReasonPhrase())
                                .message("Access denied. You don't have permission to access this resource.")
                                .errors(null)
                                .path(request.getRequestURI())
                                .build();

                objectMapper.writeValue(response.getOutputStream(), errorResponse);
        }
}

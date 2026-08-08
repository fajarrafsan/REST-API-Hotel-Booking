package com.room_service.security.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class FeignAuthRequestInterceptor implements RequestInterceptor {

    private static final String ACCESS_TOKEN_COOKIE = "access_token";
    private static final String INTERNAL_TOKEN_HEADER = "X-Internal-Token";

    @Value("${internal.token.secret}")
    private String internalTokenSecret;

    @Override
    public void apply(RequestTemplate template) {
        // Always attach internal token so service-to-service calls pass InternalTokenFilter.
        template.header(INTERNAL_TOKEN_HEADER, internalTokenSecret);

        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return;
        }

        HttpServletRequest request = attributes.getRequest();

        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader != null && !authHeader.isBlank()) {
            template.header(HttpHeaders.AUTHORIZATION, authHeader);
            log.trace("[FeignAuth] Forwarded Authorization header to Feign client.");
            return;
        }

        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if (ACCESS_TOKEN_COOKIE.equals(cookie.getName())) {
                    template.header(HttpHeaders.AUTHORIZATION, "Bearer " + cookie.getValue());
                    template.header(HttpHeaders.COOKIE, ACCESS_TOKEN_COOKIE + "=" + cookie.getValue());
                    log.trace("[FeignAuth] Forwarded access_token cookie as Bearer token to Feign client.");
                    break;
                }
            }
        }
    }
}

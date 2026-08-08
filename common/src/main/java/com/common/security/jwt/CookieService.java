package com.common.security.jwt;

import java.time.Duration;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class CookieService {
    public static final String ACCESS_TOKEN_COOKIE = "access_token";
    public static final String REFRESH_TOKEN_COOKIE = "refresh_token";

    private final CookieProperties cookieProperties;

    public ResponseCookie createAccessTokenCookie(String token, @NonNull Duration maxAge) {
        log.debug("[Cookie] Creating access token cookie. MaxAge: {} seconds", maxAge.getSeconds());
        return buildCookie(ACCESS_TOKEN_COOKIE, token, maxAge, "/");
    }

    public ResponseCookie createRefreshTokenCookie(String token, @NonNull Duration maxAge) {
        log.debug("[Cookie] Creating refresh token cookie. MaxAge: {} seconds", maxAge.getSeconds());
        return buildCookie(REFRESH_TOKEN_COOKIE, token, maxAge, "/api/auth");
    }

    public ResponseCookie clearAccessTokenCookie() {
        log.debug("[Cookie] Clearing access token cookie.");
        return buildCookie(ACCESS_TOKEN_COOKIE, "", Duration.ZERO, "/");
    }

    public ResponseCookie clearRefreshTokenCookie() {
        log.debug("[Cookie] Clearing refresh token cookie.");
        return buildCookie(REFRESH_TOKEN_COOKIE, "", Duration.ZERO, "/api/auth");
    }

    public Optional<String> getCookieValue(HttpServletRequest request, String cookieName) {
        Cookie[] cookies = request.getCookies();

        if (cookies == null || cookies.length == 0) {
            log.debug("[Cookie] No cookies found in request.");
            return Optional.empty();
        }

        Optional<String> value = Arrays.stream(cookies)
                .filter(Objects::nonNull)
                .filter(cookie -> cookieName.equals(cookie.getName()))
                .map(Cookie::getValue)
                .findFirst();

        if (value.isEmpty()) {
            log.debug("[Cookie] Requested cookie '{}' not found in request.", cookieName);
        } else {
            log.debug("[Cookie] Successfully retrieved value for cookie: {}", cookieName);
        }
        return value;
    }

    private ResponseCookie buildCookie(
            @NonNull String name,
            String value,
            @NonNull Duration maxAge,
            String path) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(cookieProperties.isSecure())
                .sameSite(cookieProperties.getSameSite())
                .path(path)
                .maxAge(maxAge)
                .build();
    }
}

package com.Roomly.hotel_management_system.security.jwt;

import java.time.Duration;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

import org.springframework.http.ResponseCookie;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class CookieService {
    public static final String ACCESS_TOKEN_COOKIE = "access_token";
    public static final String REFRESH_TOKEN_COOKIE = "refresh_token";

    private final CookieProperties cookieProperties;

    public ResponseCookie createAccessTokenCookie(String token, @NonNull Duration maxAge) {
        log.debug("[Cookie] Generating Access Token cookie. Max age: {} seconds", maxAge.getSeconds());
        return buildCookie(ACCESS_TOKEN_COOKIE, token, maxAge, "/");
    }

    public ResponseCookie createRefreshTokenCookie(String token, @NonNull Duration maxAge) {
        log.debug("[Cookie] Generating Refresh Token cookie. Max age: {} seconds", maxAge.getSeconds());
        return buildCookie(REFRESH_TOKEN_COOKIE, token, maxAge, "/");
    }

    @SuppressWarnings("null")
    public ResponseCookie clearAccessTokenCookie() {
        log.debug("[Cookie] Clearing Access Token cookie.");
        return buildCookie(ACCESS_TOKEN_COOKIE, "", Duration.ZERO, "/");
    }

    @SuppressWarnings("null")
    public ResponseCookie clearRefreshTokenCookie() {
        log.debug("[Cookie] Clearing Refresh Token cookie.");
        return buildCookie(REFRESH_TOKEN_COOKIE, "", Duration.ZERO, "/");
    }

    public Optional<String> getCookieValue(HttpServletRequest request, String cookieName) {
        log.trace("[Cookie] Extracting cookie value for: {}", cookieName);

        Cookie[] cookies = request.getCookies();

        if (cookies == null || cookies.length == 0) {
            log.trace("[Cookie] No cookies found in the incoming request.");
            return Optional.empty();
        }

        Optional<String> cookieValue = Arrays.stream(cookies)
                .filter(Objects::nonNull)
                .filter(cookie -> cookieName.equals(cookie.getName()))
                .map(cookie -> cookie.getValue())
                .findFirst();

        if (cookieValue.isPresent()) {
            log.trace("[Cookie] Cookie '{}' successfully retrieved.", cookieName);
        } else {
            log.trace("[Cookie] Cookie '{}' not found in the request headers.", cookieName);
        }

        return cookieValue;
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

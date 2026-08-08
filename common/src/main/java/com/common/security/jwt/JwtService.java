package com.common.security.jwt;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.stereotype.Service;

import com.common.security.config.JwtProperties;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class JwtService {
    private final JwtProperties jwtProperties;

    private SecretKey signingKey;

    @PostConstruct
    public void init() {
        signingKey = Keys.hmacShaKeyFor(
                jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
        log.info("[JWT] Signing key initialized successfully.");
    }

    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    public Long extractUserId(String token) {
        Number number = extractAllClaims(token)
                .get("userId", Number.class);
        return number.longValue();
    }

    public String extractRole(String token) {
        return extractAllClaims(token)
                .get("role", String.class);
    }

    public Long extractHotelId(String token) {
        Number number = extractAllClaims(token)
                .get("hotelId", Number.class);
        return number != null ? number.longValue() : null;
    }

    public TokenType extractTokenType(String token) {
        String type = extractAllClaims(token)
                .get("type", String.class);
        return TokenType.valueOf(type);
    }

    public boolean isTokenValid(String token, String username, TokenType expectedType) {
        boolean isValid = extractUsername(token).equals(username)
                && extractTokenType(token) == expectedType
                && !isTokenExpired(token);

        if (!isValid) {
            log.warn("[JWT] Validation failed for user: {}. Expected type: {}", username, expectedType);
        }
        return isValid;
    }

    public boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    public Date extractExpiration(String token) {
        return extractAllClaims(token).getExpiration();
    }

    private Claims extractAllClaims(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (ExpiredJwtException e) {
            log.warn("[JWT] Token is expired: {}", e.getMessage());
            throw e;
        } catch (SignatureException e) {
            log.error("[JWT] Invalid token signature detected. Possible tampering attempt!");
            throw e;
        } catch (MalformedJwtException | IllegalArgumentException e) {
            log.error("[JWT] Invalid or corrupted token format: {}", e.getMessage());
            throw e;
        }
    }
}

package com.Roomly.hotel_management_system.security.jwt;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import javax.crypto.SecretKey;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import com.Roomly.hotel_management_system.security.config.JwtProperties;
import com.Roomly.hotel_management_system.user.models.User;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.SignatureException;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class JwtService {
    private final JwtProperties jwtProperties;

    private SecretKey signingKey;

    @PostConstruct
    public void init() {
        signingKey = Keys.hmacShaKeyFor(
                jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
        log.info("[JWT] Signing key initialized successfully.");
    }

    public String generateAccessToken(User user) {
        return buildToken(
                user,
                jwtProperties.getAccessExpirationMs(),
                TokenType.ACCESS);
    }

    public String generateRefreshToken(User user) {
        return buildToken(
                user,
                jwtProperties.getRefreshExpirationMs(),
                TokenType.REFRESH);
    }

    private String buildToken(
            User user,
            Long expiration,
            TokenType tokenType) {

        Map<String, Object> claims = new HashMap<>();

        claims.put("userId", user.getId());
        claims.put("role", user.getRole().name());
        claims.put("type", tokenType.name());
        if (user.getHotelId() != null) {
            claims.put("hotelId", user.getHotelId());
        }

        log.debug("[JWT] Generating {} token for user: {}", tokenType, user.getEmail());

        return Jwts.builder()
                .claims(claims)
                .subject(user.getEmail())
                .issuedAt(new Date())
                .expiration(
                        new Date(System.currentTimeMillis() + expiration))
                .signWith(signingKey)
                .compact();
    }

    public boolean isTokenValid(
            String token,
            UserDetails userDetails,
            TokenType expectedType) {

        return isTokenValid(
                token,
                userDetails.getUsername(),
                expectedType);
    }

    public boolean isTokenValid(
            String token,
            String username,
            TokenType expectedType) {

        boolean isValid = extractUsername(token).equals(username)
                && extractTokenType(token) == expectedType
                && !isTokenExpired(token);

        if (!isValid) {
            log.warn("[JWT] Validation failed for user: {}. Expected type: {}", username, expectedType);
        }

        return isValid;

    }

    public boolean isAccessToken(String token) {
        return extractTokenType(token) == TokenType.ACCESS;
    }

    public boolean isRefreshToken(String token) {
        return extractTokenType(token) == TokenType.REFRESH;
    }

    public boolean isTokenExpired(String token) {

        return extractExpiration(token)
                .before(new Date());
    }

    public Date extractExpiration(String token) {

        return extractAllClaims(token)
                .getExpiration();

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

    public TokenType extractTokenType(String token) {

        String type = extractAllClaims(token)
                .get("type", String.class);

        return TokenType.valueOf(type);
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

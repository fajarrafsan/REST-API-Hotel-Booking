package com.Roomly.hotel_management_system.auth.services;

import java.time.Duration;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.Roomly.hotel_management_system.security.redis.RedisKeyPrefix;
import com.Roomly.hotel_management_system.security.redis.RedisService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenService {
    private static final Duration REFRESH_TOKEN_TTL = Duration.ofDays(7);

    private final RedisService redisService;

    public void saveRefreshToken(Long userId, String refreshToken) {
        redisService.set(RedisKeyPrefix.refreshTokenKey(userId), refreshToken, REFRESH_TOKEN_TTL);
        log.info("Saving refresh token for userId: {}", userId);

    }

    public Optional<String> getRefreshToken(Long userId) {
        log.info("Fetching refresh token for userId: {}", userId);
        return redisService.get(RedisKeyPrefix.refreshTokenKey(userId));

    }

    public void deleteRefreshToken(Long userId) {
        redisService.delete(RedisKeyPrefix.refreshTokenKey(userId));
        log.info("Deleting refresh token for userId: {}", userId);

    }

    public boolean matches(Long userId, String refreshToken) {

        return getRefreshToken(userId)
                .map(stored -> stored.equals(refreshToken))
                .orElse(false);
                
    }
}

package com.Roomly.hotel_management_system.auth.services.otp;

import java.time.Duration;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.Roomly.hotel_management_system.security.redis.RedisKeyPrefix;
import com.Roomly.hotel_management_system.security.redis.RedisService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminOtpService {

    private static final Duration OTP_TTL = Duration.ofMinutes(5);

    private final RedisService redisService;

    private final OtpGenerator otpGenerator;

    private final PasswordEncoder passwordEncoder;

    public String createOtp(Long userId) {

        String otp = otpGenerator.generate6DigitOtp();
        String hashedOtp = passwordEncoder.encode(otp);

        redisService.set(RedisKeyPrefix.adminOtpKey(userId), hashedOtp, OTP_TTL);
        log.debug("[AdminOtpService] Generated and stored hashed OTP in Redis for user ID: {}", userId);
        return otp;

    }

    public boolean verifyOtp(Long userId, String rawOtp) {

        boolean isValid = redisService.get(RedisKeyPrefix.adminOtpKey(userId))
                .map(storedHash -> passwordEncoder.matches(rawOtp, storedHash))
                .orElse(false);

        if (!isValid) {
            log.debug("[AdminOtpService] OTP verification failed at Redis level for user ID: {}", userId);
        }

        return isValid;

    }

    public void deleteOtp(Long userId) {

        redisService.delete(RedisKeyPrefix.adminOtpKey(userId));
        log.debug("[AdminOtpService] Deleted OTP from Redis for user ID: {}", userId);
    }
}

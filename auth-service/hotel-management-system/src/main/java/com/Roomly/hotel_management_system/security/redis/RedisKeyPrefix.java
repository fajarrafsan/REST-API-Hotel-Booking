package com.Roomly.hotel_management_system.security.redis;

public final class RedisKeyPrefix {
    private RedisKeyPrefix() {
    }

    public static final String ADMIN_OTP = "admin_otp:";
    public static final String REFRESH_TOKEN = "refresh_token:";

    public static String refreshTokenKey(Long userId) {
        return REFRESH_TOKEN + userId;
    }

    public static String adminOtpKey(Long userId) {
        return ADMIN_OTP + userId;
    }
}

package com.Roomly.hotel_management_system.auth.services.otp;

import java.security.SecureRandom;

import org.springframework.stereotype.Component;

@Component
public class OtpGenerator {
    private final SecureRandom random = new SecureRandom();

    public String generate6DigitOtp() {
        return String.format("%06d", random.nextInt(1_000_000));
    }
}

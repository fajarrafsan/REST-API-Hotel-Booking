package com.Roomly.hotel_management_system.common.constant;

public final class MessageConstants {
    private MessageConstants() {
    }

    // Auth
    public static final String EMAIL_ALREADY_EXISTS = "Email already exists";

    public static final String LOGIN_SUCCESS = "Login successful";

    public static final String REFRESH_SUCCESS = "Token refreshed successfully";

    public static final String REGISTER_SUCCESS = "Register successful";

    public static final String INVALID_CREDENTIALS = "Invalid email or password";

    public static final String INVALID_REFRESH_TOKEN = "Invalid or expired refresh token";

    public static final String OTP_SENT = "OTP sent to your email";

    public static final String OTP_VERIFIED = "OTP verified successfully";

    public static final String INVALID_OTP = "Invalid OTP";

    // Hotel
    public static final String HOTEL_CREATED = "Hotel created successfully";

    public static final String HOTEL_UPDATED = "Hotel updated successfully";

    public static final String HOTEL_DELETED = "Hotel deleted successfully";

    public static final String HOTEL_NOT_FOUND = "Hotel not found";

    // User
    public static final String USER_NOT_FOUND = "User not found";

    public static final String ADMIN_OTP_SENT = "OTP sent to admin email";
}

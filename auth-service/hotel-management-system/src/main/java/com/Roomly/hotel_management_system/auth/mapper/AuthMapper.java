package com.Roomly.hotel_management_system.auth.mapper;

import org.springframework.stereotype.Component;

import com.Roomly.hotel_management_system.auth.dto.request.RegisterRequestDto;
import com.Roomly.hotel_management_system.auth.dto.response.AuthResponseDto;
import com.Roomly.hotel_management_system.auth.dto.response.LoginResultDto;
import com.Roomly.hotel_management_system.auth.dto.response.RegisterResponseDto;
import com.Roomly.hotel_management_system.user.models.User;
import com.Roomly.hotel_management_system.user.models.UserStatus;

@Component
public class AuthMapper {

    public User toUser(RegisterRequestDto request) {

        return User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .build();

    }

    public User toUserFromStaffRequest(com.Roomly.hotel_management_system.auth.dto.request.CreateStaffRequestDto request) {
        return User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .role(request.getRole())
                .hotelId(request.getHotelId())
                .build();
    }

    public com.Roomly.hotel_management_system.auth.dto.response.StaffResponseDto toStaffResponse(User user) {
        return com.Roomly.hotel_management_system.auth.dto.response.StaffResponseDto.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole())
                .hotelId(user.getHotelId())
                .status(user.getStatus())
                .active(user.getStatus() == UserStatus.ACTIVE)
                .build();
    }

    public RegisterResponseDto toRegisterResponse(User user) {

        return RegisterResponseDto.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole())
                .build();

    }

    public AuthResponseDto toAuthResponse(User user) {

        return AuthResponseDto.builder()
                .userId(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole())
                .hotelId(user.getHotelId())
                .build();

    }

    public LoginResultDto toLoginResult(
            User user,
            String accessToken,
            String refreshToken,
            String message) {
        return LoginResultDto.builder()
                .otpRequired(false)
                .message(message)
                .user(toAuthResponse(user))
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .build();
    }

    public LoginResultDto toOtpRequired(User user, String message) {
        return LoginResultDto.builder()
                .otpRequired(true)
                .message(message)
                .user(toAuthResponse(user))
                .build();
    }
}

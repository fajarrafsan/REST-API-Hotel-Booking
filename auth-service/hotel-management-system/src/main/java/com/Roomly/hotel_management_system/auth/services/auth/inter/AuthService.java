package com.Roomly.hotel_management_system.auth.services.auth.inter;

import com.Roomly.hotel_management_system.auth.dto.request.AdminOtpRequestDto;
import com.Roomly.hotel_management_system.auth.dto.request.LoginRequestDto;
import com.Roomly.hotel_management_system.auth.dto.request.RefreshTokenRequestDto;
import com.Roomly.hotel_management_system.auth.dto.request.RegisterRequestDto;
import com.Roomly.hotel_management_system.auth.dto.response.LoginResultDto;
import com.Roomly.hotel_management_system.auth.dto.response.RegisterResponseDto;
import com.Roomly.hotel_management_system.auth.dto.response.UserProfileResponseDto;

public interface AuthService {
    RegisterResponseDto register(RegisterRequestDto request);

    LoginResultDto login(LoginRequestDto request);

    LoginResultDto verifyAdminOtp(AdminOtpRequestDto request);
    
    UserProfileResponseDto me(String email);

    LoginResultDto refreshToken(RefreshTokenRequestDto request);

    void logout(RefreshTokenRequestDto request);

    com.Roomly.hotel_management_system.auth.dto.response.StaffResponseDto createStaff(com.Roomly.hotel_management_system.auth.dto.request.CreateStaffRequestDto request);

    java.util.List<com.Roomly.hotel_management_system.auth.dto.response.StaffResponseDto> listStaff();

    com.Roomly.hotel_management_system.auth.dto.response.StaffResponseDto deactivateStaff(Long id);

    LoginResultDto googleLogin(com.Roomly.hotel_management_system.auth.dto.request.GoogleLoginRequestDto request);
}

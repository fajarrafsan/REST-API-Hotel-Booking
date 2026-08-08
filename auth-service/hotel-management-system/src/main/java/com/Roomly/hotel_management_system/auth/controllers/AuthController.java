package com.Roomly.hotel_management_system.auth.controllers;

import java.time.Duration;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.Roomly.hotel_management_system.auth.dto.request.AdminOtpRequestDto;
import com.Roomly.hotel_management_system.auth.dto.request.LoginRequestDto;
import com.Roomly.hotel_management_system.auth.dto.request.RefreshTokenRequestDto;
import com.Roomly.hotel_management_system.auth.dto.request.RegisterRequestDto;
import com.Roomly.hotel_management_system.auth.dto.response.LoginResultDto;
import com.Roomly.hotel_management_system.auth.dto.response.RegisterResponseDto;
import com.Roomly.hotel_management_system.auth.dto.response.UserProfileResponseDto;
import com.Roomly.hotel_management_system.auth.services.auth.inter.AuthService;
import com.Roomly.hotel_management_system.common.constant.MessageConstants;
import com.Roomly.hotel_management_system.common.response.ApiResponse;
import com.Roomly.hotel_management_system.common.response.ResponseFactory;
import com.Roomly.hotel_management_system.exception.InvalidTokenException;
import com.Roomly.hotel_management_system.security.config.JwtProperties;
import com.Roomly.hotel_management_system.security.jwt.CookieService;
import com.Roomly.hotel_management_system.security.jwt.CustomUserDetails;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

        private final AuthService authService;

        private final CookieService cookieService;

        private final JwtProperties jwtProperties;

        @SuppressWarnings("null")
        private ResponseEntity<ApiResponse<LoginResultDto>> buildAuthResponse(
                        LoginResultDto result) {

                ResponseEntity.BodyBuilder response = ResponseEntity.ok();

                if (result.getAccessToken() != null) {

                        response.header(
                                        HttpHeaders.SET_COOKIE,
                                        cookieService.createAccessTokenCookie(
                                                        result.getAccessToken(),
                                                        Duration.ofMillis(jwtProperties.getAccessExpirationMs()))
                                                        .toString());

                        log.info("[Auth] Successfully stored the access token in the cookie.");
                        response.header(
                                        HttpHeaders.SET_COOKIE,
                                        cookieService.createRefreshTokenCookie(
                                                        result.getRefreshToken(),
                                                        Duration.ofMillis(jwtProperties.getRefreshExpirationMs()))
                                                        .toString());
                        log.info("[Auth] Successfully stored the refresh token in the cookie.");
                }

                return response.body(
                                ApiResponse.<LoginResultDto>builder()
                                                .message(result.getMessage())
                                                .data(result)
                                                .build());
        }

        @PostMapping("/register")
        public ResponseEntity<ApiResponse<RegisterResponseDto>> register(
                        @Valid @RequestBody RegisterRequestDto request) {

                log.info("[Auth] Registration requested for email: {}", request.getEmail());

                RegisterResponseDto response = authService.register(request);

                log.info("[Auth] Registration successful for user id: {}, email: {}",
                                response.getId(), response.getEmail());

                return ResponseFactory.created(
                                MessageConstants.REGISTER_SUCCESS,
                                response);

        }

        @PostMapping("/login")
        public ResponseEntity<ApiResponse<LoginResultDto>> login(
                        @Valid @RequestBody LoginRequestDto request) {

                log.info("[Auth] Login requested for email: {}", request.getEmail());

                LoginResultDto result = authService.login(request);

                log.info("[Auth] Login successful for email: {}", request.getEmail());

                return buildAuthResponse(result);
        }

        @PostMapping("/google")
        public ResponseEntity<ApiResponse<LoginResultDto>> googleLogin(
                        @Valid @RequestBody com.Roomly.hotel_management_system.auth.dto.request.GoogleLoginRequestDto request) {

                log.info("[Auth] Google Login requested.");

                LoginResultDto result = authService.googleLogin(request);

                log.info("[Auth] Google Login successful.");

                return buildAuthResponse(result);
        }

        @PostMapping("/admin/verify-otp")
        public ResponseEntity<ApiResponse<LoginResultDto>> verifyOtp(
                        @RequestBody AdminOtpRequestDto request) {

                log.info("[Auth] Admin OTP verification requested for email: {}", request.getEmail());

                LoginResultDto result = authService.verifyAdminOtp(request);

                log.info("[Auth] Admin OTP verification successful for email: {}", request.getEmail());

                return buildAuthResponse(result);
        }

        @PostMapping("/refresh")
        public ResponseEntity<ApiResponse<LoginResultDto>> refresh(
                        HttpServletRequest request) {

                log.info("[Auth] Token refresh requested");

                String token = cookieService.getCookieValue(
                                request,
                                CookieService.REFRESH_TOKEN_COOKIE).orElseThrow(
                                                () -> {
                                                        log.warn("[Auth] Token refresh failed: refresh token cookie missing");
                                                        return new InvalidTokenException(
                                                                        MessageConstants.INVALID_REFRESH_TOKEN);
                                                });

                log.debug("[Auth] Refresh token found, invoking token refresh service");

                LoginResultDto result = authService.refreshToken(
                                RefreshTokenRequestDto.builder().refreshToken(token).build());

                log.info("[Auth] Token refresh successful");

                return buildAuthResponse(result);
        }

        @GetMapping("/me")
        public ResponseEntity<ApiResponse<UserProfileResponseDto>> me(
                        @AuthenticationPrincipal CustomUserDetails user) {

                log.info("[Auth] Profile requested for username: {}",
                                user != null ? user.getUsername() : "null");

                if (user == null) {
                        log.warn("[Auth] Profile requested without authenticated user");
                        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                        .body(ApiResponse.<UserProfileResponseDto>builder()
                                                        .message("Unauthorized")
                                                        .build());
                }

                UserProfileResponseDto response = authService.me(user.getUsername());

                log.info("[Auth] Profile retrieved successfully for username: {}", user.getUsername());

                return ResponseFactory.ok("Success", response);
        }

        @PostMapping("/logout")
        public ResponseEntity<Void> logout(
                        HttpServletRequest request) {

                log.info("[Auth] Logout requested");

                String token = cookieService.getCookieValue(
                                request,
                                CookieService.REFRESH_TOKEN_COOKIE).orElse(null);

                if (token != null) {
                        log.debug("[Auth] Refresh token found, invoking logout service");
                        authService.logout(
                                        RefreshTokenRequestDto.builder().refreshToken(token).build());
                } else {
                        log.warn("[Auth] Logout requested without refresh token cookie");
                }

                log.info("[Auth] Logout successful");

                return ResponseEntity.ok()
                                .header(HttpHeaders.SET_COOKIE,
                                                cookieService.clearAccessTokenCookie().toString())
                                .header(HttpHeaders.SET_COOKIE,
                                                cookieService.clearRefreshTokenCookie().toString())
                                .build();
        }
}

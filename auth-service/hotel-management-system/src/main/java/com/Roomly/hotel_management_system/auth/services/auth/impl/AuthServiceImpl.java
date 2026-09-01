package com.Roomly.hotel_management_system.auth.services.auth.impl;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;

import java.util.Collections;
import java.util.UUID;

import com.Roomly.hotel_management_system.auth.dto.request.AdminOtpRequestDto;
import com.Roomly.hotel_management_system.auth.dto.request.LoginRequestDto;
import com.Roomly.hotel_management_system.auth.dto.request.RefreshTokenRequestDto;
import com.Roomly.hotel_management_system.auth.dto.request.RegisterRequestDto;
import com.Roomly.hotel_management_system.auth.dto.response.LoginResultDto;
import com.Roomly.hotel_management_system.auth.dto.response.RegisterResponseDto;
import com.Roomly.hotel_management_system.auth.dto.response.UserProfileResponseDto;
import com.Roomly.hotel_management_system.auth.mapper.AuthMapper;
import com.Roomly.hotel_management_system.auth.services.RefreshTokenService;
import com.Roomly.hotel_management_system.auth.services.auth.inter.AuthService;
import com.Roomly.hotel_management_system.auth.services.otp.AdminOtpService;
import com.Roomly.hotel_management_system.auth.services.otp.EmailService;
import com.Roomly.hotel_management_system.common.constant.MessageConstants;
import com.Roomly.hotel_management_system.exception.EmailAlreadyExistsException;
import com.Roomly.hotel_management_system.exception.InvalidCredentialsException;
import com.Roomly.hotel_management_system.exception.InvalidTokenException;
import com.Roomly.hotel_management_system.exception.ResourceNotFoundException;
import com.Roomly.hotel_management_system.security.jwt.CustomUserDetails;
import com.Roomly.hotel_management_system.security.jwt.JwtService;
import com.Roomly.hotel_management_system.security.jwt.TokenType;
import com.Roomly.hotel_management_system.user.models.Role;
import com.Roomly.hotel_management_system.user.models.User;
import com.Roomly.hotel_management_system.user.models.UserStatus;
import com.Roomly.hotel_management_system.user.repository.UserRepository;

import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true) // Default semua operasi adalah read-only untuk keamanan data
public class AuthServiceImpl implements AuthService {

    @org.springframework.beans.factory.annotation.Value("${app.google.client-id}")
    private String googleClientId;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthMapper authMapper;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final AdminOtpService adminOtpService;
    private final EmailService emailService;

    @Override
    @Transactional // PERBAIKAN: Diubah menjadi transaksi reguler (write) agar proses pendaftaran tersimpan di database
    public RegisterResponseDto register(RegisterRequestDto request) {
        log.info("[AuthService] Attempting to register new user with email: {}", request.getEmail());

        if (userRepository.existsByEmail(request.getEmail())) {
            log.warn("[AuthService] Registration failed. Email already exists: {}", request.getEmail());
            throw new EmailAlreadyExistsException(MessageConstants.EMAIL_ALREADY_EXISTS);
        }

        User user = authMapper.toUser(request);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.CUSTOMER);
        user.setStatus(UserStatus.ACTIVE);

        User savedUser = userRepository.save(user);
        log.info("[AuthService] Successfully registered user with ID: {} and Email: {}", savedUser.getId(), savedUser.getEmail());

        return authMapper.toRegisterResponse(savedUser);
    }

    @Override
    @Transactional // Diperlukan transaksi aktif karena memicu pembuatan OTP admin
    public LoginResultDto login(LoginRequestDto request) {
        log.info("[AuthService] Attempting login for email: {}", request.getEmail());

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> {
                    log.warn("[AuthService] Login failed. Email not registered: {}", request.getEmail());
                    return new InvalidCredentialsException(MessageConstants.INVALID_CREDENTIALS);
                });

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            log.warn("[AuthService] Login failed. Incorrect password for email: {}", request.getEmail());
            throw new InvalidCredentialsException(MessageConstants.INVALID_CREDENTIALS);
        }

        if (user.getStatus() == UserStatus.INACTIVE) {
            log.warn("[AuthService] Login failed. Account is deactivated for email: {}", request.getEmail());
            throw new InvalidCredentialsException("Account is deactivated");
        }

        return completeLogin(user);
    }

    @Override
    @Transactional
    public LoginResultDto verifyAdminOtp(AdminOtpRequestDto request) {
        log.info("[AuthService] Attempting to verify Admin OTP for email: {}", request.getEmail());

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> {
                    log.warn("[AuthService] Admin OTP verification failed. Email not found: {}", request.getEmail());
                    return new InvalidCredentialsException(MessageConstants.INVALID_CREDENTIALS);
                });

        if (user.getRole() != Role.ADMIN) {
            log.warn("[AuthService] SECURITY ALERT: User ID {} tried to verify Admin OTP but has role: {}", user.getId(), user.getRole());
            throw new InvalidCredentialsException(MessageConstants.INVALID_CREDENTIALS);
        }

        boolean valid = adminOtpService.verifyOtp(user.getId(), request.getOtp());
        if (!valid) {
            log.warn("[AuthService] Admin OTP verification failed. Invalid or expired OTP for user ID: {}", user.getId());
            throw new InvalidTokenException(MessageConstants.INVALID_OTP);
        }

        adminOtpService.deleteOtp(user.getId());
        log.info("[AuthService] Successfully verified Admin OTP and completed login for user ID: {}", user.getId());

        return generateLoginResult(user, MessageConstants.LOGIN_SUCCESS);
    }

    @Override
    @Transactional
    public LoginResultDto refreshToken(RefreshTokenRequestDto request) {
        log.info("[AuthService] Received request to refresh token.");
        
        try {
            String refreshToken = request.getRefreshToken();
            Long userId = extractAndValidateUserId(refreshToken);

            User user = userRepository.findById(userId)
                    .orElseThrow(() -> {
                        log.warn("[AuthService] Refresh failed. User ID {} not found", userId);
                        return new InvalidTokenException(MessageConstants.INVALID_REFRESH_TOKEN);
                    });

            validateStoredRefreshToken(userId, refreshToken);
            validateTokenExpiration(refreshToken, user);

            String newAccessToken = jwtService.generateAccessToken(user);
            String newRefreshToken = jwtService.generateRefreshToken(user);

            refreshTokenService.saveRefreshToken(user.getId(), newRefreshToken);
            log.info("[AuthService] Successfully refreshed token for user ID: {}", userId);

            return authMapper.toLoginResult(user, newAccessToken, newRefreshToken, MessageConstants.REFRESH_SUCCESS);

        } catch (InvalidTokenException | JwtException ex) {
            log.warn("[AuthService] Refresh token process failed: {}", ex.getMessage());
            throw new InvalidTokenException(MessageConstants.INVALID_REFRESH_TOKEN);
        }
    }

    @Override
    @Transactional
    public void logout(RefreshTokenRequestDto request) {
        log.info("[AuthService] Attempting to logout.");
        String refreshToken = request.getRefreshToken();

        try {
            Long userId = jwtService.extractUserId(refreshToken);
            if (userId != null) {
                refreshTokenService.deleteRefreshToken(userId);
                log.info("[AuthService] Successfully logged out user with ID: {}", userId);
            } else {
                log.warn("[AuthService] Logout failed. User ID could not be extracted from the provided token.");
            }
        } catch (JwtException e) {
            log.warn("[AuthService] Logout extraction exception: {}", e.getMessage());
        }
    }

    @Override
    public UserProfileResponseDto me(String email) {
        log.info("[AuthService] Attempting to fetch profile for user with email: {}", email);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> {
                    log.warn("[AuthService] Profile fetch failed. User not found with email: {}", email);
                    return new InvalidCredentialsException(MessageConstants.USER_NOT_FOUND);
                });

        log.info("[AuthService] Successfully fetched profile for user ID: {} and Email: {}", user.getId(), user.getEmail());

        return UserProfileResponseDto.builder()
                .userId(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole())
                .hotelId(user.getHotelId())
                .build();
    }

    // ==========================================
    // PRIVATE HELPER METHODS (Merapikan Logika)
    // ==========================================

    /**
     * Titik keputusan tunggal untuk SEMUA jalur login (password maupun Google):
     * jika role user ADMIN, wajib kirim OTP dulu sebelum token diterbitkan;
     * selain itu langsung terbitkan token. Dipakai oleh login() dan googleLogin()
     * agar keduanya konsisten menegakkan aturan OTP admin yang sama.
     */
    private LoginResultDto completeLogin(User user) {
        if (user.getRole() == Role.ADMIN) {
            log.info("[AuthService] Admin login detected. Generating OTP for user: {}", user.getEmail());
            String otp = adminOtpService.createOtp(user.getId());
            emailService.sendAdminOtp(user.getEmail(), otp);

            return authMapper.toOtpRequired(user, MessageConstants.ADMIN_OTP_SENT);
        }

        log.info("[AuthService] Successfully logged in standard user ID: {}", user.getId());
        return generateLoginResult(user, MessageConstants.LOGIN_SUCCESS);
    }

    /**
     * Membantu pembuatan Token Akses, Token Refresh,
     * penyimpanan token di Redis, serta pemetaan hasil Login.
     */
    private LoginResultDto generateLoginResult(User user, String message) {
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        
        refreshTokenService.saveRefreshToken(user.getId(), refreshToken);
        
        return authMapper.toLoginResult(user, accessToken, refreshToken, message);
    }

    /**
     * Mengekstrak User ID dari refresh token serta melakukan validasi awal.
     */
    private Long extractAndValidateUserId(String refreshToken) {
        Long userId = jwtService.extractUserId(refreshToken);
        if (userId == null) {
            log.warn("[AuthService] Failed to extract user ID from the provided refresh token.");
            throw new InvalidTokenException(MessageConstants.INVALID_REFRESH_TOKEN);
        }
        log.debug("[AuthService] Successfully extracted user ID: {} from refresh token", userId);
        return userId;
    }

    /**
     * Memvalidasi kecocokan token yang dikirim dengan token yang tersimpan di cache Redis.
     */
    private void validateStoredRefreshToken(Long userId, String providedToken) {
        String tokenFromRedis = refreshTokenService.getRefreshToken(userId)
                .orElseThrow(() -> {
                    log.warn("[AuthService] Refresh token not found in Redis for user ID: {}", userId);
                    return new InvalidTokenException(MessageConstants.INVALID_REFRESH_TOKEN);
                });

        if (!providedToken.equals(tokenFromRedis)) {
            log.warn("[AuthService] Token mismatch for user ID: {}. Potential token reuse attack detected!", userId);
            throw new InvalidTokenException(MessageConstants.INVALID_REFRESH_TOKEN);
        }
    }

    /**
     * Memvalidasi apakah token sudah kedaluwarsa atau tidak valid secara struktural JWT.
     */
    private void validateTokenExpiration(String refreshToken, User user) {
        if (!jwtService.isTokenValid(refreshToken, new CustomUserDetails(user), TokenType.REFRESH)) {
            log.warn("[AuthService] Refresh token is invalid or expired for user ID: {}", user.getId());
            throw new InvalidTokenException(MessageConstants.INVALID_REFRESH_TOKEN);
        }
    }

    @Override
    @Transactional
    public com.Roomly.hotel_management_system.auth.dto.response.StaffResponseDto createStaff(com.Roomly.hotel_management_system.auth.dto.request.CreateStaffRequestDto request) {
        log.info("[AuthService] Super admin creating new staff with email: {}", request.getEmail());

        if (userRepository.existsByEmail(request.getEmail())) {
            log.warn("[AuthService] Staff creation failed. Email already exists: {}", request.getEmail());
            throw new EmailAlreadyExistsException(MessageConstants.EMAIL_ALREADY_EXISTS);
        }

        if (request.getRole() == Role.CUSTOMER) {
            log.warn("[AuthService] Staff creation failed. Cannot assign CUSTOMER role via staff endpoint.");
            throw new IllegalArgumentException("Cannot assign CUSTOMER role via staff endpoint");
        }

        User user = authMapper.toUserFromStaffRequest(request);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setStatus(UserStatus.ACTIVE);

        User savedUser = userRepository.save(user);
        log.info("[AuthService] Successfully created staff user with ID: {} and Email: {}", savedUser.getId(), savedUser.getEmail());

        return authMapper.toStaffResponse(savedUser);
    }

    @Override
    public java.util.List<com.Roomly.hotel_management_system.auth.dto.response.StaffResponseDto> listStaff() {
        log.info("[AuthService] Fetching all staff members");
        return userRepository.findAll().stream()
                .filter(user -> user.getRole() != Role.CUSTOMER)
                .map(authMapper::toStaffResponse)
                .collect(java.util.stream.Collectors.toList());
    }

    @Override
    @Transactional
    public com.Roomly.hotel_management_system.auth.dto.response.StaffResponseDto deactivateStaff(Long id) {
        log.info("[AuthService] Deactivating user with ID: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));

        if (user.getRole() == Role.CUSTOMER) {
             throw new IllegalArgumentException("Customer accounts cannot be managed via staff endpoints");
        }

        user.setStatus(UserStatus.INACTIVE);
        User savedUser = userRepository.save(user);
        log.info("[AuthService] Successfully deactivated user ID: {}", id);

        return authMapper.toStaffResponse(savedUser);
    }

    @Override
    @Transactional
    public LoginResultDto googleLogin(com.Roomly.hotel_management_system.auth.dto.request.GoogleLoginRequestDto request) {
        log.info("[AuthService] Google Login verification request starting.");
        try {
            GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), new GsonFactory())
                    .setAudience(Collections.singletonList(googleClientId))
                    .build();

            GoogleIdToken idToken = verifier.verify(request.getIdToken());
            if (idToken == null) {
                log.warn("[AuthService] Google Login failed. Invalid ID Token");
                throw new InvalidCredentialsException("Invalid Google ID Token");
            }

            GoogleIdToken.Payload payload = idToken.getPayload();
            String email = payload.getEmail();
            String name = (String) payload.get("name");

            User user = userRepository.findByEmail(email).orElseGet(() -> {
                log.info("[AuthService] Auto-registering new customer email from Google sign-in: {}", email);
                User newUser = User.builder()
                        .fullName(name != null ? name : email)
                        .email(email)
                        .password(passwordEncoder.encode(UUID.randomUUID().toString()))
                        .role(Role.CUSTOMER)
                        .status(UserStatus.ACTIVE)
                        .build();
                return userRepository.save(newUser);
            });

            if (user.getStatus() == UserStatus.INACTIVE) {
                log.warn("[AuthService] Google login failed. User account is deactivated: {}", email);
                throw new InvalidCredentialsException("Account is deactivated");
            }

            return completeLogin(user);
        } catch (InvalidCredentialsException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("[AuthService] Google token verification error: ", ex);
            throw new InvalidCredentialsException("Failed to verify Google ID Token");
        }
    }
}
